package com.zifang.z.erp.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;
import com.zifang.z.erp.core.domain.entity.ErpStockTransferDO;
import com.zifang.z.erp.core.domain.entity.ErpStockTransferItemDO;
import com.zifang.z.erp.core.domain.mapper.ErpMaterialMapper;
import com.zifang.z.erp.core.domain.mapper.ErpStockTransferItemMapper;
import com.zifang.z.erp.core.domain.mapper.ErpStockTransferMapper;
import com.zifang.z.erp.core.domain.mapper.ErpWarehouseMapper;
import com.zifang.z.erp.core.service.ErpInventoryService;
import com.zifang.z.erp.core.service.ErpOrderItemCommand;
import com.zifang.z.erp.core.service.ErpStockTransferDetail;
import com.zifang.z.erp.core.service.ErpStockTransferService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 库存调拨服务实现：源仓出库 + 目标仓入库，各写一条 TRANSFER 流水.
 */
@Service
public class ErpStockTransferServiceImpl implements ErpStockTransferService {

    @Resource
    private ErpStockTransferMapper transferMapper;
    @Resource
    private ErpStockTransferItemMapper itemMapper;
    @Resource
    private ErpWarehouseMapper warehouseMapper;
    @Resource
    private ErpMaterialMapper materialMapper;
    @Resource
    private ErpInventoryService inventoryService;

    @Override
    public List<ErpStockTransferDO> list(String keyword, Long fromWarehouseId, Long toWarehouseId, String status) {
        QueryWrapper<ErpStockTransferDO> qw = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like("transfer_no", keyword).or().like("remark", keyword).or().like("owner", keyword));
        }
        if (fromWarehouseId != null) {
            qw.eq("from_warehouse_id", fromWarehouseId);
        }
        if (toWarehouseId != null) {
            qw.eq("to_warehouse_id", toWarehouseId);
        }
        if (StringUtils.hasText(status)) {
            qw.eq("status", status);
        }
        qw.orderByDesc("id");
        return transferMapper.selectList(qw);
    }

    @Override
    public ErpStockTransferDetail getById(Long id) {
        ErpStockTransferDO transfer = requireTransfer(id);
        List<ErpStockTransferItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpStockTransferItemDO>().eq("transfer_id", id).orderByAsc("id"));
        return new ErpStockTransferDetail(transfer, items);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpStockTransferDetail create(ErpStockTransferDO transfer, List<ErpOrderItemCommand> items) {
        if (transfer == null) {
            throw new ErpBusinessException("调拨单内容不能为空");
        }
        if (transfer.getFromWarehouseId() == null) {
            throw new ErpBusinessException("源仓库不能为空");
        }
        if (transfer.getToWarehouseId() == null) {
            throw new ErpBusinessException("目标仓库不能为空");
        }
        if (transfer.getFromWarehouseId().equals(transfer.getToWarehouseId())) {
            throw new ErpBusinessException("源仓库与目标仓库不能相同");
        }
        if (warehouseMapper.selectById(transfer.getFromWarehouseId()) == null) {
            throw new ErpBusinessException(404, "源仓库不存在: " + transfer.getFromWarehouseId());
        }
        if (warehouseMapper.selectById(transfer.getToWarehouseId()) == null) {
            throw new ErpBusinessException(404, "目标仓库不存在: " + transfer.getToWarehouseId());
        }
        if (items == null || items.isEmpty()) {
            throw new ErpBusinessException("调拨明细不能为空");
        }

        Date now = new Date();
        transfer.setId(null);
        if (!StringUtils.hasText(transfer.getTransferNo())) {
            transfer.setTransferNo(ErpPurchaseOrderServiceImpl.generateOrderNo("TR"));
        }
        transfer.setStatus(ErpStockTransferDO.STATUS_DRAFT);
        transfer.setTransferredTime(null);
        transfer.setCreateTime(now);
        transfer.setUpdateTime(now);
        transferMapper.insert(transfer);

        List<ErpStockTransferItemDO> persisted = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            ErpOrderItemCommand cmd = items.get(i);
            ErpMaterialDO material = resolveMaterial(cmd, i);
            BigDecimal qty = requirePositiveQuantity(cmd, i);
            ErpStockTransferItemDO item = new ErpStockTransferItemDO();
            item.setTransferId(transfer.getId());
            item.setMaterialId(material.getId());
            item.setQuantity(qty);
            item.setCreateTime(now);
            itemMapper.insert(item);
            persisted.add(item);
        }
        return new ErpStockTransferDetail(transfer, persisted);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpStockTransferDetail complete(Long id, String operator) {
        ErpStockTransferDO transfer = requireTransfer(id);
        if (!ErpStockTransferDO.STATUS_DRAFT.equals(transfer.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的调拨单可以完成调拨，当前状态: " + transfer.getStatus());
        }
        List<ErpStockTransferItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpStockTransferItemDO>().eq("transfer_id", id).orderByAsc("material_id"));
        if (items == null || items.isEmpty()) {
            throw new ErpBusinessException("调拨单没有明细，无法完成调拨");
        }
        Date now = new Date();
        int updated = transferMapper.update(null, new UpdateWrapper<ErpStockTransferDO>()
                .eq("id", id)
                .eq("status", ErpStockTransferDO.STATUS_DRAFT)
                .set("status", ErpStockTransferDO.STATUS_DONE)
                .set("transferred_time", now)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的调拨单可以完成调拨，当前状态: " + latestStatusForUpdate(id));
        }
        for (ErpStockTransferItemDO item : items) {
            inventoryService.stockOut(transfer.getFromWarehouseId(), item.getMaterialId(), item.getQuantity(),
                    "TRANSFER", transfer.getId(), "调拨出库 " + transfer.getTransferNo(), operator);
            inventoryService.stockIn(transfer.getToWarehouseId(), item.getMaterialId(), item.getQuantity(),
                    "TRANSFER", transfer.getId(), "调拨入库 " + transfer.getTransferNo(), operator);
        }
        transfer.setStatus(ErpStockTransferDO.STATUS_DONE);
        transfer.setTransferredTime(now);
        transfer.setUpdateTime(now);
        return new ErpStockTransferDetail(transfer, items);
    }

    @Override
    public ErpStockTransferDO cancel(Long id) {
        ErpStockTransferDO transfer = requireTransfer(id);
        if (!ErpStockTransferDO.STATUS_DRAFT.equals(transfer.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的调拨单可以取消，当前状态: " + transfer.getStatus());
        }
        Date now = new Date();
        int updated = transferMapper.update(null, new UpdateWrapper<ErpStockTransferDO>()
                .eq("id", id)
                .eq("status", ErpStockTransferDO.STATUS_DRAFT)
                .set("status", ErpStockTransferDO.STATUS_CANCELLED)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的调拨单可以取消，当前状态: " + latestStatusForUpdate(id));
        }
        transfer.setStatus(ErpStockTransferDO.STATUS_CANCELLED);
        transfer.setUpdateTime(now);
        return transfer;
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public boolean delete(Long id) {
        ErpStockTransferDO transfer = requireTransfer(id);
        if (!ErpStockTransferDO.STATUS_DRAFT.equals(transfer.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的调拨单可以删除，当前状态: " + transfer.getStatus());
        }
        int deleted = transferMapper.delete(new QueryWrapper<ErpStockTransferDO>()
                .eq("id", id).eq("status", ErpStockTransferDO.STATUS_DRAFT));
        if (deleted == 0) {
            throw new ErpBusinessException("仅草稿状态的调拨单可以删除，当前状态: " + latestStatusForUpdate(id));
        }
        itemMapper.delete(new QueryWrapper<ErpStockTransferItemDO>().eq("transfer_id", id));
        return true;
    }


    /** 锁定读最新状态（避免 REPEATABLE_READ 旧快照读出过期状态用于报错文案）。 */
    private String latestStatusForUpdate(Long id) {
        ErpStockTransferDO latest = transferMapper.selectOne(new QueryWrapper<ErpStockTransferDO>().eq("id", id).last("FOR UPDATE"));
        if (latest == null) {
            throw new ErpBusinessException(404, "调拨单不存在: " + id);
        }
        return latest.getStatus();
    }

    private ErpStockTransferDO requireTransfer(Long id) {
        if (id == null) {
            throw new ErpBusinessException("调拨单 ID 不能为空");
        }
        ErpStockTransferDO transfer = transferMapper.selectById(id);
        if (transfer == null) {
            throw new ErpBusinessException(404, "调拨单不存在: " + id);
        }
        return transfer;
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
