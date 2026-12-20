package com.zifang.z.erp.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;
import com.zifang.z.erp.core.domain.entity.ErpPurchaseItemDO;
import com.zifang.z.erp.core.domain.entity.ErpPurchaseOrderDO;
import com.zifang.z.erp.core.domain.mapper.ErpMaterialMapper;
import com.zifang.z.erp.core.domain.mapper.ErpPurchaseItemMapper;
import com.zifang.z.erp.core.domain.mapper.ErpPurchaseOrderMapper;
import com.zifang.z.erp.core.domain.mapper.ErpSupplierMapper;
import com.zifang.z.erp.core.domain.mapper.ErpWarehouseMapper;
import com.zifang.z.erp.core.service.ErpInventoryService;
import com.zifang.z.erp.core.service.ErpOrderItemCommand;
import com.zifang.z.erp.core.service.ErpPurchaseOrderDetail;
import com.zifang.z.erp.core.service.ErpPurchaseOrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 采购单服务实现.
 */
@Service
public class ErpPurchaseOrderServiceImpl implements ErpPurchaseOrderService {

    @Resource
    private ErpPurchaseOrderMapper orderMapper;
    @Resource
    private ErpPurchaseItemMapper itemMapper;
    @Resource
    private ErpSupplierMapper supplierMapper;
    @Resource
    private ErpWarehouseMapper warehouseMapper;
    @Resource
    private ErpMaterialMapper materialMapper;
    @Resource
    private ErpInventoryService inventoryService;

    @Override
    public List<ErpPurchaseOrderDO> list(String keyword, Long supplierId, String status) {
        QueryWrapper<ErpPurchaseOrderDO> qw = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like("order_no", keyword).or().like("remark", keyword).or().like("owner", keyword));
        }
        if (supplierId != null) {
            qw.eq("supplier_id", supplierId);
        }
        if (StringUtils.hasText(status)) {
            qw.eq("status", status);
        }
        qw.orderByDesc("id");
        return orderMapper.selectList(qw);
    }

    @Override
    public ErpPurchaseOrderDetail getById(Long id) {
        ErpPurchaseOrderDO order = requireOrder(id);
        List<ErpPurchaseItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpPurchaseItemDO>().eq("order_id", id).orderByAsc("id"));
        return new ErpPurchaseOrderDetail(order, items);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpPurchaseOrderDetail create(ErpPurchaseOrderDO order, List<ErpOrderItemCommand> items) {
        if (order == null) {
            throw new ErpBusinessException("采购单内容不能为空");
        }
        if (order.getSupplierId() == null) {
            throw new ErpBusinessException("供应商不能为空");
        }
        if (supplierMapper.selectById(order.getSupplierId()) == null) {
            throw new ErpBusinessException(404, "供应商不存在: " + order.getSupplierId());
        }
        if (order.getWarehouseId() == null) {
            throw new ErpBusinessException("入库仓库不能为空");
        }
        if (warehouseMapper.selectById(order.getWarehouseId()) == null) {
            throw new ErpBusinessException(404, "仓库不存在: " + order.getWarehouseId());
        }
        if (items == null || items.isEmpty()) {
            throw new ErpBusinessException("采购明细不能为空");
        }

        Date now = new Date();
        order.setId(null);
        if (!StringUtils.hasText(order.getOrderNo())) {
            order.setOrderNo(generateOrderNo("PO"));
        }
        order.setStatus(ErpPurchaseOrderDO.STATUS_DRAFT);
        order.setReceivedTime(null);
        order.setCreateTime(now);
        order.setUpdateTime(now);

        BigDecimal total = BigDecimal.ZERO;
        List<ErpPurchaseItemDO> persisted = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            ErpOrderItemCommand cmd = items.get(i);
            ErpMaterialDO material = resolveMaterial(cmd, i);
            BigDecimal qty = requirePositiveQuantity(cmd, i);
            BigDecimal unitPrice = cmd.getUnitPrice() != null ? cmd.getUnitPrice()
                    : (material.getCostPrice() != null ? material.getCostPrice() : BigDecimal.ZERO);
            if (unitPrice.compareTo(BigDecimal.ZERO) < 0) {
                throw new ErpBusinessException("第 " + (i + 1) + " 行单价不能为负数");
            }
            BigDecimal amount = qty.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
            ErpPurchaseItemDO item = new ErpPurchaseItemDO();
            item.setMaterialId(material.getId());
            item.setQuantity(qty);
            item.setUnitPrice(unitPrice);
            item.setAmount(amount);
            item.setCreateTime(now);
            persisted.add(item);
            total = total.add(amount);
        }
        order.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
        orderMapper.insert(order);

        for (ErpPurchaseItemDO item : persisted) {
            item.setOrderId(order.getId());
            itemMapper.insert(item);
        }
        return new ErpPurchaseOrderDetail(order, persisted);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpPurchaseOrderDetail receive(Long id, String operator) {
        ErpPurchaseOrderDO order = requireOrder(id);
        if (!ErpPurchaseOrderDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的采购单可以收货，当前状态: " + order.getStatus());
        }
        List<ErpPurchaseItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpPurchaseItemDO>().eq("order_id", id).orderByAsc("material_id"));
        if (items == null || items.isEmpty()) {
            throw new ErpBusinessException("采购单没有明细，无法收货");
        }
        // 先 CAS 抢占状态（行锁串行化）：并发重复收货只有一笔能更新成功，失败方拿到最新状态报错
        Date now = new Date();
        int updated = orderMapper.update(null, new UpdateWrapper<ErpPurchaseOrderDO>()
                .eq("id", id)
                .eq("status", ErpPurchaseOrderDO.STATUS_DRAFT)
                .set("status", ErpPurchaseOrderDO.STATUS_RECEIVED)
                .set("received_time", now)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的采购单可以收货，当前状态: " + latestStatusForUpdate(id));
        }
        for (ErpPurchaseItemDO item : items) {
            inventoryService.stockIn(order.getWarehouseId(), item.getMaterialId(), item.getQuantity(),
                    "PURCHASE", order.getId(), "采购收货 " + order.getOrderNo(), operator);
        }
        order.setStatus(ErpPurchaseOrderDO.STATUS_RECEIVED);
        order.setReceivedTime(now);
        order.setUpdateTime(now);
        return new ErpPurchaseOrderDetail(order, items);
    }

    @Override
    public ErpPurchaseOrderDO cancel(Long id) {
        ErpPurchaseOrderDO order = requireOrder(id);
        if (!ErpPurchaseOrderDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的采购单可以取消，当前状态: " + order.getStatus());
        }
        Date now = new Date();
        int updated = orderMapper.update(null, new UpdateWrapper<ErpPurchaseOrderDO>()
                .eq("id", id)
                .eq("status", ErpPurchaseOrderDO.STATUS_DRAFT)
                .set("status", ErpPurchaseOrderDO.STATUS_CANCELLED)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的采购单可以取消，当前状态: " + latestStatusForUpdate(id));
        }
        order.setStatus(ErpPurchaseOrderDO.STATUS_CANCELLED);
        order.setUpdateTime(now);
        return order;
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public boolean delete(Long id) {
        ErpPurchaseOrderDO order = requireOrder(id);
        if (!ErpPurchaseOrderDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的采购单可以删除，当前状态: " + order.getStatus());
        }
        // 条件删除：仅草稿可删；并发收货/取消时只有一方成功
        int deleted = orderMapper.delete(new QueryWrapper<ErpPurchaseOrderDO>()
                .eq("id", id).eq("status", ErpPurchaseOrderDO.STATUS_DRAFT));
        if (deleted == 0) {
            throw new ErpBusinessException("仅草稿状态的采购单可以删除，当前状态: " + latestStatusForUpdate(id));
        }
        itemMapper.delete(new QueryWrapper<ErpPurchaseItemDO>().eq("order_id", id));
        return true;
    }


    /** 锁定读最新状态（避免 REPEATABLE_READ 旧快照读出过期状态用于报错文案）。 */
    private String latestStatusForUpdate(Long id) {
        ErpPurchaseOrderDO latest = orderMapper.selectOne(new QueryWrapper<ErpPurchaseOrderDO>().eq("id", id).last("FOR UPDATE"));
        if (latest == null) {
            throw new ErpBusinessException(404, "采购单不存在: " + id);
        }
        return latest.getStatus();
    }

    private ErpPurchaseOrderDO requireOrder(Long id) {
        if (id == null) {
            throw new ErpBusinessException("采购单 ID 不能为空");
        }
        ErpPurchaseOrderDO order = orderMapper.selectById(id);
        if (order == null) {
            throw new ErpBusinessException(404, "采购单不存在: " + id);
        }
        return order;
    }

    private ErpMaterialDO resolveMaterial(ErpOrderItemCommand cmd, int index) {
        if (cmd == null || cmd.getMaterialId() == null) {
            throw new ErpBusinessException("第 " + (index + 1) + " 行物料不能为空");
        }
        ErpMaterialDO material = materialMapper.selectById(cmd.getMaterialId());
        if (material == null) {
            throw new ErpBusinessException(404, "第 " + (index + 1) + " 行物料不存在: " + cmd.getMaterialId());
        }
        return material;
    }

    private BigDecimal requirePositiveQuantity(ErpOrderItemCommand cmd, int index) {
        if (cmd.getQuantity() == null || cmd.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ErpBusinessException("第 " + (index + 1) + " 行数量必须大于 0");
        }
        return cmd.getQuantity();
    }

    static String generateOrderNo(String prefix) {
        String ts = new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date());
        int rand = ThreadLocalRandom.current().nextInt(10, 100);
        return prefix + ts + rand;
    }
}
