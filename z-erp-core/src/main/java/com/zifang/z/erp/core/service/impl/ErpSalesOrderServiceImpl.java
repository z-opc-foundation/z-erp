package com.zifang.z.erp.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;
import com.zifang.z.erp.core.domain.entity.ErpSalesItemDO;
import com.zifang.z.erp.core.domain.entity.ErpSalesOrderDO;
import com.zifang.z.erp.core.domain.mapper.ErpMaterialMapper;
import com.zifang.z.erp.core.domain.mapper.ErpSalesItemMapper;
import com.zifang.z.erp.core.domain.mapper.ErpSalesOrderMapper;
import com.zifang.z.erp.core.domain.mapper.ErpWarehouseMapper;
import com.zifang.z.erp.core.service.ErpInventoryService;
import com.zifang.z.erp.core.service.ErpOrderItemCommand;
import com.zifang.z.erp.core.service.ErpSalesOrderDetail;
import com.zifang.z.erp.core.service.ErpSalesOrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 销售单服务实现.
 */
@Service
public class ErpSalesOrderServiceImpl implements ErpSalesOrderService {

    @Resource
    private ErpSalesOrderMapper orderMapper;
    @Resource
    private ErpSalesItemMapper itemMapper;
    @Resource
    private ErpWarehouseMapper warehouseMapper;
    @Resource
    private ErpMaterialMapper materialMapper;
    @Resource
    private ErpInventoryService inventoryService;

    @Override
    public List<ErpSalesOrderDO> list(String keyword, String customerName, String status) {
        QueryWrapper<ErpSalesOrderDO> qw = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like("order_no", keyword).or().like("remark", keyword).or().like("owner", keyword));
        }
        if (StringUtils.hasText(customerName)) {
            qw.like("customer_name", customerName);
        }
        if (StringUtils.hasText(status)) {
            qw.eq("status", status);
        }
        qw.orderByDesc("id");
        return orderMapper.selectList(qw);
    }

    @Override
    public ErpSalesOrderDetail getById(Long id) {
        ErpSalesOrderDO order = requireOrder(id);
        List<ErpSalesItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpSalesItemDO>().eq("order_id", id).orderByAsc("id"));
        return new ErpSalesOrderDetail(order, items);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpSalesOrderDetail create(ErpSalesOrderDO order, List<ErpOrderItemCommand> items) {
        if (order == null) {
            throw new ErpBusinessException("销售单内容不能为空");
        }
        if (!StringUtils.hasText(order.getCustomerName())) {
            throw new ErpBusinessException("客户名称不能为空");
        }
        if (order.getWarehouseId() == null) {
            throw new ErpBusinessException("发货仓库不能为空");
        }
        if (warehouseMapper.selectById(order.getWarehouseId()) == null) {
            throw new ErpBusinessException(404, "仓库不存在: " + order.getWarehouseId());
        }
        if (items == null || items.isEmpty()) {
            throw new ErpBusinessException("销售明细不能为空");
        }

        Date now = new Date();
        order.setId(null);
        if (!StringUtils.hasText(order.getOrderNo())) {
            order.setOrderNo(ErpPurchaseOrderServiceImpl.generateOrderNo("SO"));
        }
        order.setStatus(ErpSalesOrderDO.STATUS_DRAFT);
        order.setShippedTime(null);
        order.setCreateTime(now);
        order.setUpdateTime(now);

        BigDecimal total = BigDecimal.ZERO;
        List<ErpSalesItemDO> persisted = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            ErpOrderItemCommand cmd = items.get(i);
            ErpMaterialDO material = resolveMaterial(cmd, i);
            BigDecimal qty = requirePositiveQuantity(cmd, i);
            BigDecimal unitPrice = cmd.getUnitPrice() != null ? cmd.getUnitPrice()
                    : (material.getPrice() != null ? material.getPrice() : BigDecimal.ZERO);
            if (unitPrice.compareTo(BigDecimal.ZERO) < 0) {
                throw new ErpBusinessException("第 " + (i + 1) + " 行单价不能为负数");
            }
            BigDecimal amount = qty.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
            ErpSalesItemDO item = new ErpSalesItemDO();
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

        for (ErpSalesItemDO item : persisted) {
            item.setOrderId(order.getId());
            itemMapper.insert(item);
        }
        return new ErpSalesOrderDetail(order, persisted);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpSalesOrderDetail ship(Long id, String operator) {
        ErpSalesOrderDO order = requireOrder(id);
        if (!ErpSalesOrderDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的销售单可以发货，当前状态: " + order.getStatus());
        }
        List<ErpSalesItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpSalesItemDO>().eq("order_id", id).orderByAsc("material_id"));
        if (items == null || items.isEmpty()) {
            throw new ErpBusinessException("销售单没有明细，无法发货");
        }
        // 先 CAS 抢占状态（行锁串行化）：并发重复发货只有一笔能成功，避免重复扣库存
        Date now = new Date();
        int updated = orderMapper.update(null, new UpdateWrapper<ErpSalesOrderDO>()
                .eq("id", id)
                .eq("status", ErpSalesOrderDO.STATUS_DRAFT)
                .set("status", ErpSalesOrderDO.STATUS_SHIPPED)
                .set("shipped_time", now)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的销售单可以发货，当前状态: " + latestStatusForUpdate(id));
        }
        for (ErpSalesItemDO item : items) {
            inventoryService.stockOut(order.getWarehouseId(), item.getMaterialId(), item.getQuantity(),
                    "SALE", order.getId(), "销售发货 " + order.getOrderNo(), operator);
        }
        order.setStatus(ErpSalesOrderDO.STATUS_SHIPPED);
        order.setShippedTime(now);
        order.setUpdateTime(now);
        return new ErpSalesOrderDetail(order, items);
    }

    @Override
    public ErpSalesOrderDO cancel(Long id) {
        ErpSalesOrderDO order = requireOrder(id);
        if (!ErpSalesOrderDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的销售单可以取消，当前状态: " + order.getStatus());
        }
        Date now = new Date();
        int updated = orderMapper.update(null, new UpdateWrapper<ErpSalesOrderDO>()
                .eq("id", id)
                .eq("status", ErpSalesOrderDO.STATUS_DRAFT)
                .set("status", ErpSalesOrderDO.STATUS_CANCELLED)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的销售单可以取消，当前状态: " + latestStatusForUpdate(id));
        }
        order.setStatus(ErpSalesOrderDO.STATUS_CANCELLED);
        order.setUpdateTime(now);
        return order;
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public boolean delete(Long id) {
        ErpSalesOrderDO order = requireOrder(id);
        if (!ErpSalesOrderDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的销售单可以删除，当前状态: " + order.getStatus());
        }
        int deleted = orderMapper.delete(new QueryWrapper<ErpSalesOrderDO>()
                .eq("id", id).eq("status", ErpSalesOrderDO.STATUS_DRAFT));
        if (deleted == 0) {
            throw new ErpBusinessException("仅草稿状态的销售单可以删除，当前状态: " + latestStatusForUpdate(id));
        }
        itemMapper.delete(new QueryWrapper<ErpSalesItemDO>().eq("order_id", id));
        return true;
    }


    /** 锁定读最新状态（避免 REPEATABLE_READ 旧快照读出过期状态用于报错文案）。 */
    private String latestStatusForUpdate(Long id) {
        ErpSalesOrderDO latest = orderMapper.selectOne(new QueryWrapper<ErpSalesOrderDO>().eq("id", id).last("FOR UPDATE"));
        if (latest == null) {
            throw new ErpBusinessException(404, "销售单不存在: " + id);
        }
        return latest.getStatus();
    }

    private ErpSalesOrderDO requireOrder(Long id) {
        if (id == null) {
            throw new ErpBusinessException("销售单 ID 不能为空");
        }
        ErpSalesOrderDO order = orderMapper.selectById(id);
        if (order == null) {
            throw new ErpBusinessException(404, "销售单不存在: " + id);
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
}
