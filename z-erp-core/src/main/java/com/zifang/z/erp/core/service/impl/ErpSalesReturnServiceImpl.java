package com.zifang.z.erp.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;
import com.zifang.z.erp.core.domain.entity.ErpSalesReturnDO;
import com.zifang.z.erp.core.domain.entity.ErpSalesReturnItemDO;
import com.zifang.z.erp.core.domain.mapper.ErpMaterialMapper;
import com.zifang.z.erp.core.domain.mapper.ErpSalesReturnItemMapper;
import com.zifang.z.erp.core.domain.mapper.ErpSalesReturnMapper;
import com.zifang.z.erp.core.domain.mapper.ErpWarehouseMapper;
import com.zifang.z.erp.core.service.ErpInventoryService;
import com.zifang.z.erp.core.service.ErpOrderItemCommand;
import com.zifang.z.erp.core.service.ErpSalesReturnDetail;
import com.zifang.z.erp.core.service.ErpSalesReturnService;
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
 * 销售退货服务实现：退货入库增加库存并写 IN 流水.
 */
@Service
public class ErpSalesReturnServiceImpl implements ErpSalesReturnService {

    @Resource
    private ErpSalesReturnMapper returnMapper;
    @Resource
    private ErpSalesReturnItemMapper itemMapper;
    @Resource
    private ErpWarehouseMapper warehouseMapper;
    @Resource
    private ErpMaterialMapper materialMapper;
    @Resource
    private ErpInventoryService inventoryService;

    @Override
    public List<ErpSalesReturnDO> list(String keyword, String customerName, String status) {
        QueryWrapper<ErpSalesReturnDO> qw = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like("return_no", keyword).or().like("remark", keyword).or().like("owner", keyword));
        }
        if (StringUtils.hasText(customerName)) {
            qw.like("customer_name", customerName);
        }
        if (StringUtils.hasText(status)) {
            qw.eq("status", status);
        }
        qw.orderByDesc("id");
        return returnMapper.selectList(qw);
    }

    @Override
    public ErpSalesReturnDetail getById(Long id) {
        ErpSalesReturnDO order = requireOrder(id);
        List<ErpSalesReturnItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpSalesReturnItemDO>().eq("return_id", id).orderByAsc("id"));
        return new ErpSalesReturnDetail(order, items);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpSalesReturnDetail create(ErpSalesReturnDO order, List<ErpOrderItemCommand> items) {
        if (order == null) {
            throw new ErpBusinessException("销售退货单内容不能为空");
        }
        if (!StringUtils.hasText(order.getCustomerName())) {
            throw new ErpBusinessException("客户名称不能为空");
        }
        if (order.getWarehouseId() == null) {
            throw new ErpBusinessException("退货入库仓库不能为空");
        }
        if (warehouseMapper.selectById(order.getWarehouseId()) == null) {
            throw new ErpBusinessException(404, "仓库不存在: " + order.getWarehouseId());
        }
        if (items == null || items.isEmpty()) {
            throw new ErpBusinessException("退货明细不能为空");
        }

        Date now = new Date();
        order.setId(null);
        if (!StringUtils.hasText(order.getReturnNo())) {
            order.setReturnNo(ErpPurchaseOrderServiceImpl.generateOrderNo("SR"));
        }
        order.setStatus(ErpSalesReturnDO.STATUS_DRAFT);
        order.setReturnedTime(null);
        order.setCreateTime(now);
        order.setUpdateTime(now);

        BigDecimal total = BigDecimal.ZERO;
        List<ErpSalesReturnItemDO> persisted = new ArrayList<>();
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
            ErpSalesReturnItemDO item = new ErpSalesReturnItemDO();
            item.setMaterialId(material.getId());
            item.setQuantity(qty);
            item.setUnitPrice(unitPrice);
            item.setAmount(amount);
            item.setCreateTime(now);
            persisted.add(item);
            total = total.add(amount);
        }
        order.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
        returnMapper.insert(order);

        for (ErpSalesReturnItemDO item : persisted) {
            item.setReturnId(order.getId());
            itemMapper.insert(item);
        }
        return new ErpSalesReturnDetail(order, persisted);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpSalesReturnDetail returnIn(Long id, String operator) {
        ErpSalesReturnDO order = requireOrder(id);
        if (!ErpSalesReturnDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的销售退货单可以退货入库，当前状态: " + order.getStatus());
        }
        List<ErpSalesReturnItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpSalesReturnItemDO>().eq("return_id", id).orderByAsc("material_id"));
        if (items == null || items.isEmpty()) {
            throw new ErpBusinessException("销售退货单没有明细，无法退货入库");
        }
        Date now = new Date();
        int updated = returnMapper.update(null, new UpdateWrapper<ErpSalesReturnDO>()
                .eq("id", id)
                .eq("status", ErpSalesReturnDO.STATUS_DRAFT)
                .set("status", ErpSalesReturnDO.STATUS_RETURNED)
                .set("returned_time", now)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的销售退货单可以退货入库，当前状态: " + latestStatusForUpdate(id));
        }
        for (ErpSalesReturnItemDO item : items) {
            inventoryService.stockIn(order.getWarehouseId(), item.getMaterialId(), item.getQuantity(),
                    "SALE_RETURN", order.getId(), "销售退货入库 " + order.getReturnNo(), operator);
        }
        order.setStatus(ErpSalesReturnDO.STATUS_RETURNED);
        order.setReturnedTime(now);
        order.setUpdateTime(now);
        return new ErpSalesReturnDetail(order, items);
    }

    @Override
    public ErpSalesReturnDO cancel(Long id) {
        ErpSalesReturnDO order = requireOrder(id);
        if (!ErpSalesReturnDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的销售退货单可以取消，当前状态: " + order.getStatus());
        }
        Date now = new Date();
        int updated = returnMapper.update(null, new UpdateWrapper<ErpSalesReturnDO>()
                .eq("id", id)
                .eq("status", ErpSalesReturnDO.STATUS_DRAFT)
                .set("status", ErpSalesReturnDO.STATUS_CANCELLED)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的销售退货单可以取消，当前状态: " + latestStatusForUpdate(id));
        }
        order.setStatus(ErpSalesReturnDO.STATUS_CANCELLED);
        order.setUpdateTime(now);
        return order;
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public boolean delete(Long id) {
        ErpSalesReturnDO order = requireOrder(id);
        if (!ErpSalesReturnDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的销售退货单可以删除，当前状态: " + order.getStatus());
        }
        int deleted = returnMapper.delete(new QueryWrapper<ErpSalesReturnDO>()
                .eq("id", id).eq("status", ErpSalesReturnDO.STATUS_DRAFT));
        if (deleted == 0) {
            throw new ErpBusinessException("仅草稿状态的销售退货单可以删除，当前状态: " + latestStatusForUpdate(id));
        }
        itemMapper.delete(new QueryWrapper<ErpSalesReturnItemDO>().eq("return_id", id));
        return true;
    }


    /** 锁定读最新状态（避免 REPEATABLE_READ 旧快照读出过期状态用于报错文案）。 */
    private String latestStatusForUpdate(Long id) {
        ErpSalesReturnDO latest = returnMapper.selectOne(new QueryWrapper<ErpSalesReturnDO>().eq("id", id).last("FOR UPDATE"));
        if (latest == null) {
            throw new ErpBusinessException(404, "销售退货单不存在: " + id);
        }
        return latest.getStatus();
    }

    private ErpSalesReturnDO requireOrder(Long id) {
        if (id == null) {
            throw new ErpBusinessException("销售退货单 ID 不能为空");
        }
        ErpSalesReturnDO order = returnMapper.selectById(id);
        if (order == null) {
            throw new ErpBusinessException(404, "销售退货单不存在: " + id);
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
