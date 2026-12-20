package com.zifang.z.erp.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;
import com.zifang.z.erp.core.domain.entity.ErpPurchaseReturnDO;
import com.zifang.z.erp.core.domain.entity.ErpPurchaseReturnItemDO;
import com.zifang.z.erp.core.domain.mapper.ErpMaterialMapper;
import com.zifang.z.erp.core.domain.mapper.ErpPurchaseReturnItemMapper;
import com.zifang.z.erp.core.domain.mapper.ErpPurchaseReturnMapper;
import com.zifang.z.erp.core.domain.mapper.ErpSupplierMapper;
import com.zifang.z.erp.core.domain.mapper.ErpWarehouseMapper;
import com.zifang.z.erp.core.service.ErpInventoryService;
import com.zifang.z.erp.core.service.ErpOrderItemCommand;
import com.zifang.z.erp.core.service.ErpPurchaseReturnDetail;
import com.zifang.z.erp.core.service.ErpPurchaseReturnService;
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
 * 采购退货服务实现：退货出库扣减库存并写 OUT 流水.
 */
@Service
public class ErpPurchaseReturnServiceImpl implements ErpPurchaseReturnService {

    @Resource
    private ErpPurchaseReturnMapper returnMapper;
    @Resource
    private ErpPurchaseReturnItemMapper itemMapper;
    @Resource
    private ErpSupplierMapper supplierMapper;
    @Resource
    private ErpWarehouseMapper warehouseMapper;
    @Resource
    private ErpMaterialMapper materialMapper;
    @Resource
    private ErpInventoryService inventoryService;

    @Override
    public List<ErpPurchaseReturnDO> list(String keyword, Long supplierId, String status) {
        QueryWrapper<ErpPurchaseReturnDO> qw = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like("return_no", keyword).or().like("remark", keyword).or().like("owner", keyword));
        }
        if (supplierId != null) {
            qw.eq("supplier_id", supplierId);
        }
        if (StringUtils.hasText(status)) {
            qw.eq("status", status);
        }
        qw.orderByDesc("id");
        return returnMapper.selectList(qw);
    }

    @Override
    public ErpPurchaseReturnDetail getById(Long id) {
        ErpPurchaseReturnDO order = requireOrder(id);
        List<ErpPurchaseReturnItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpPurchaseReturnItemDO>().eq("return_id", id).orderByAsc("id"));
        return new ErpPurchaseReturnDetail(order, items);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpPurchaseReturnDetail create(ErpPurchaseReturnDO order, List<ErpOrderItemCommand> items) {
        if (order == null) {
            throw new ErpBusinessException("采购退货单内容不能为空");
        }
        if (order.getSupplierId() == null) {
            throw new ErpBusinessException("供应商不能为空");
        }
        if (supplierMapper.selectById(order.getSupplierId()) == null) {
            throw new ErpBusinessException(404, "供应商不存在: " + order.getSupplierId());
        }
        if (order.getWarehouseId() == null) {
            throw new ErpBusinessException("退货出库仓库不能为空");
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
            order.setReturnNo(ErpPurchaseOrderServiceImpl.generateOrderNo("PR"));
        }
        order.setStatus(ErpPurchaseReturnDO.STATUS_DRAFT);
        order.setReturnedTime(null);
        order.setCreateTime(now);
        order.setUpdateTime(now);

        BigDecimal total = BigDecimal.ZERO;
        List<ErpPurchaseReturnItemDO> persisted = new ArrayList<>();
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
            ErpPurchaseReturnItemDO item = new ErpPurchaseReturnItemDO();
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

        for (ErpPurchaseReturnItemDO item : persisted) {
            item.setReturnId(order.getId());
            itemMapper.insert(item);
        }
        return new ErpPurchaseReturnDetail(order, persisted);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpPurchaseReturnDetail returnOut(Long id, String operator) {
        ErpPurchaseReturnDO order = requireOrder(id);
        if (!ErpPurchaseReturnDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的采购退货单可以退货出库，当前状态: " + order.getStatus());
        }
        List<ErpPurchaseReturnItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpPurchaseReturnItemDO>().eq("return_id", id).orderByAsc("material_id"));
        if (items == null || items.isEmpty()) {
            throw new ErpBusinessException("采购退货单没有明细，无法退货出库");
        }
        Date now = new Date();
        int updated = returnMapper.update(null, new UpdateWrapper<ErpPurchaseReturnDO>()
                .eq("id", id)
                .eq("status", ErpPurchaseReturnDO.STATUS_DRAFT)
                .set("status", ErpPurchaseReturnDO.STATUS_RETURNED)
                .set("returned_time", now)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的采购退货单可以退货出库，当前状态: " + latestStatusForUpdate(id));
        }
        for (ErpPurchaseReturnItemDO item : items) {
            inventoryService.stockOut(order.getWarehouseId(), item.getMaterialId(), item.getQuantity(),
                    "PURCHASE_RETURN", order.getId(), "采购退货出库 " + order.getReturnNo(), operator);
        }
        order.setStatus(ErpPurchaseReturnDO.STATUS_RETURNED);
        order.setReturnedTime(now);
        order.setUpdateTime(now);
        return new ErpPurchaseReturnDetail(order, items);
    }

    @Override
    public ErpPurchaseReturnDO cancel(Long id) {
        ErpPurchaseReturnDO order = requireOrder(id);
        if (!ErpPurchaseReturnDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的采购退货单可以取消，当前状态: " + order.getStatus());
        }
        Date now = new Date();
        int updated = returnMapper.update(null, new UpdateWrapper<ErpPurchaseReturnDO>()
                .eq("id", id)
                .eq("status", ErpPurchaseReturnDO.STATUS_DRAFT)
                .set("status", ErpPurchaseReturnDO.STATUS_CANCELLED)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的采购退货单可以取消，当前状态: " + latestStatusForUpdate(id));
        }
        order.setStatus(ErpPurchaseReturnDO.STATUS_CANCELLED);
        order.setUpdateTime(now);
        return order;
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public boolean delete(Long id) {
        ErpPurchaseReturnDO order = requireOrder(id);
        if (!ErpPurchaseReturnDO.STATUS_DRAFT.equals(order.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的采购退货单可以删除，当前状态: " + order.getStatus());
        }
        int deleted = returnMapper.delete(new QueryWrapper<ErpPurchaseReturnDO>()
                .eq("id", id).eq("status", ErpPurchaseReturnDO.STATUS_DRAFT));
        if (deleted == 0) {
            throw new ErpBusinessException("仅草稿状态的采购退货单可以删除，当前状态: " + latestStatusForUpdate(id));
        }
        itemMapper.delete(new QueryWrapper<ErpPurchaseReturnItemDO>().eq("return_id", id));
        return true;
    }


    /** 锁定读最新状态（避免 REPEATABLE_READ 旧快照读出过期状态用于报错文案）。 */
    private String latestStatusForUpdate(Long id) {
        ErpPurchaseReturnDO latest = returnMapper.selectOne(new QueryWrapper<ErpPurchaseReturnDO>().eq("id", id).last("FOR UPDATE"));
        if (latest == null) {
            throw new ErpBusinessException(404, "采购退货单不存在: " + id);
        }
        return latest.getStatus();
    }

    private ErpPurchaseReturnDO requireOrder(Long id) {
        if (id == null) {
            throw new ErpBusinessException("采购退货单 ID 不能为空");
        }
        ErpPurchaseReturnDO order = returnMapper.selectById(id);
        if (order == null) {
            throw new ErpBusinessException(404, "采购退货单不存在: " + id);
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
