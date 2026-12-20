package com.zifang.z.erp.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import com.zifang.z.erp.core.domain.entity.ErpInventoryDO;
import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;
import com.zifang.z.erp.core.domain.entity.ErpStocktakeDO;
import com.zifang.z.erp.core.domain.entity.ErpStocktakeItemDO;
import com.zifang.z.erp.core.domain.mapper.ErpInventoryMapper;
import com.zifang.z.erp.core.domain.mapper.ErpMaterialMapper;
import com.zifang.z.erp.core.domain.mapper.ErpStocktakeItemMapper;
import com.zifang.z.erp.core.domain.mapper.ErpStocktakeMapper;
import com.zifang.z.erp.core.domain.mapper.ErpWarehouseMapper;
import com.zifang.z.erp.core.service.ErpInventoryService;
import com.zifang.z.erp.core.service.ErpStocktakeDetail;
import com.zifang.z.erp.core.service.ErpStocktakeItemCommand;
import com.zifang.z.erp.core.service.ErpStocktakeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 库存盘点服务实现：按账面/实盘差异做盘盈入库或盘亏出库调整.
 */
@Service
public class ErpStocktakeServiceImpl implements ErpStocktakeService {

    @Resource
    private ErpStocktakeMapper stocktakeMapper;
    @Resource
    private ErpStocktakeItemMapper itemMapper;
    @Resource
    private ErpWarehouseMapper warehouseMapper;
    @Resource
    private ErpMaterialMapper materialMapper;
    @Resource
    private ErpInventoryMapper inventoryMapper;
    @Resource
    private ErpInventoryService inventoryService;

    @Override
    public List<ErpStocktakeDO> list(String keyword, Long warehouseId, String status) {
        QueryWrapper<ErpStocktakeDO> qw = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like("stocktake_no", keyword).or().like("remark", keyword).or().like("owner", keyword));
        }
        if (warehouseId != null) {
            qw.eq("warehouse_id", warehouseId);
        }
        if (StringUtils.hasText(status)) {
            qw.eq("status", status);
        }
        qw.orderByDesc("id");
        return stocktakeMapper.selectList(qw);
    }

    @Override
    public ErpStocktakeDetail getById(Long id) {
        ErpStocktakeDO stocktake = requireStocktake(id);
        List<ErpStocktakeItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpStocktakeItemDO>().eq("stocktake_id", id).orderByAsc("id"));
        return new ErpStocktakeDetail(stocktake, items);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpStocktakeDetail create(ErpStocktakeDO stocktake, List<ErpStocktakeItemCommand> items) {
        if (stocktake == null) {
            throw new ErpBusinessException("盘点单内容不能为空");
        }
        if (stocktake.getWarehouseId() == null) {
            throw new ErpBusinessException("盘点仓库不能为空");
        }
        if (warehouseMapper.selectById(stocktake.getWarehouseId()) == null) {
            throw new ErpBusinessException(404, "仓库不存在: " + stocktake.getWarehouseId());
        }

        Date now = new Date();
        stocktake.setId(null);
        if (!StringUtils.hasText(stocktake.getStocktakeNo())) {
            stocktake.setStocktakeNo(ErpPurchaseOrderServiceImpl.generateOrderNo("ST"));
        }
        stocktake.setStatus(ErpStocktakeDO.STATUS_DRAFT);
        stocktake.setDoneTime(null);
        stocktake.setCreateTime(now);
        stocktake.setUpdateTime(now);
        stocktakeMapper.insert(stocktake);

        // 构建物料 -> 实盘数 的入参映射
        Map<Long, BigDecimal> actualMap = new LinkedHashMap<>();
        if (items != null) {
            for (int i = 0; i < items.size(); i++) {
                ErpStocktakeItemCommand cmd = items.get(i);
                if (cmd == null || cmd.getMaterialId() == null) {
                    throw new ErpBusinessException("第 " + (i + 1) + " 行物料不能为空");
                }
                if (materialMapper.selectById(cmd.getMaterialId()) == null) {
                    throw new ErpBusinessException(404, "第 " + (i + 1) + " 行物料不存在: " + cmd.getMaterialId());
                }
                if (cmd.getActualQty() != null && cmd.getActualQty().compareTo(BigDecimal.ZERO) < 0) {
                    throw new ErpBusinessException("第 " + (i + 1) + " 行实盘数量不能为负数");
                }
                actualMap.put(cmd.getMaterialId(), cmd.getActualQty());
            }
        }

        // 待盘点物料：显式传入的物料，否则取该仓库当前有库存的全部物料
        List<Long> materialIds = new ArrayList<>(actualMap.keySet());
        Map<Long, BigDecimal> bookMap = new LinkedHashMap<>();
        if (materialIds.isEmpty()) {
            List<ErpInventoryDO> invs = inventoryMapper.selectList(
                    new QueryWrapper<ErpInventoryDO>().eq("warehouse_id", stocktake.getWarehouseId()).orderByAsc("material_id"));
            for (ErpInventoryDO inv : invs) {
                materialIds.add(inv.getMaterialId());
                bookMap.put(inv.getMaterialId(), nvl(inv.getQuantity()));
            }
        } else {
            List<ErpInventoryDO> invs = inventoryMapper.selectList(
                    new QueryWrapper<ErpInventoryDO>().eq("warehouse_id", stocktake.getWarehouseId()));
            for (ErpInventoryDO inv : invs) {
                bookMap.put(inv.getMaterialId(), nvl(inv.getQuantity()));
            }
        }
        if (materialIds.isEmpty()) {
            throw new ErpBusinessException("该仓库没有库存记录，无法生成盘点明细");
        }

        List<ErpStocktakeItemDO> persisted = new ArrayList<>();
        for (Long materialId : materialIds) {
            BigDecimal book = bookMap.getOrDefault(materialId, BigDecimal.ZERO);
            BigDecimal actual = actualMap.containsKey(materialId) && actualMap.get(materialId) != null
                    ? actualMap.get(materialId) : book;
            ErpStocktakeItemDO item = new ErpStocktakeItemDO();
            item.setStocktakeId(stocktake.getId());
            item.setMaterialId(materialId);
            item.setBookQty(book);
            item.setActualQty(actual);
            item.setDiffQty(actual.subtract(book));
            item.setCreateTime(now);
            itemMapper.insert(item);
            persisted.add(item);
        }
        return new ErpStocktakeDetail(stocktake, persisted);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpStocktakeDetail updateItems(Long id, List<ErpStocktakeItemCommand> items) {
        ErpStocktakeDO stocktake = requireStocktake(id);
        if (!ErpStocktakeDO.STATUS_DRAFT.equals(stocktake.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的盘点单可以录入实盘数，当前状态: " + stocktake.getStatus());
        }
        if (items == null || items.isEmpty()) {
            throw new ErpBusinessException("盘点明细不能为空");
        }
        Date now = new Date();
        // 条件更新占住盘点单行锁（仅草稿可改）：与“完成盘点 / 取消”互斥串行
        int touched = stocktakeMapper.update(null, new UpdateWrapper<ErpStocktakeDO>()
                .eq("id", id)
                .eq("status", ErpStocktakeDO.STATUS_DRAFT)
                .set("update_time", now));
        if (touched == 0) {
            throw new ErpBusinessException("仅草稿状态的盘点单可以录入实盘数，当前状态: " + latestStatusForUpdate(id));
        }
        for (int i = 0; i < items.size(); i++) {
            ErpStocktakeItemCommand cmd = items.get(i);
            if (cmd == null || cmd.getMaterialId() == null) {
                throw new ErpBusinessException("第 " + (i + 1) + " 行物料不能为空");
            }
            if (cmd.getActualQty() == null || cmd.getActualQty().compareTo(BigDecimal.ZERO) < 0) {
                throw new ErpBusinessException("第 " + (i + 1) + " 行实盘数量不能为空且不能为负数");
            }
            ErpStocktakeItemDO item = itemMapper.selectOne(new QueryWrapper<ErpStocktakeItemDO>()
                    .eq("stocktake_id", id).eq("material_id", cmd.getMaterialId()).last("LIMIT 1"));
            if (item == null) {
                throw new ErpBusinessException(404, "盘点单中不存在物料: " + cmd.getMaterialId());
            }
            item.setActualQty(cmd.getActualQty());
            item.setDiffQty(cmd.getActualQty().subtract(nvl(item.getBookQty())));
            itemMapper.updateById(item);
        }
        stocktake.setUpdateTime(now);
        List<ErpStocktakeItemDO> persisted = itemMapper.selectList(
                new QueryWrapper<ErpStocktakeItemDO>().eq("stocktake_id", id).orderByAsc("id"));
        return new ErpStocktakeDetail(stocktake, persisted);
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public ErpStocktakeDetail complete(Long id, String operator) {
        ErpStocktakeDO stocktake = requireStocktake(id);
        if (!ErpStocktakeDO.STATUS_DRAFT.equals(stocktake.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的盘点单可以完成盘点，当前状态: " + stocktake.getStatus());
        }
        List<ErpStocktakeItemDO> items = itemMapper.selectList(
                new QueryWrapper<ErpStocktakeItemDO>().eq("stocktake_id", id).orderByAsc("material_id"));
        if (items == null || items.isEmpty()) {
            throw new ErpBusinessException("盘点单没有明细，无法完成盘点");
        }
        Date now = new Date();
        int updated = stocktakeMapper.update(null, new UpdateWrapper<ErpStocktakeDO>()
                .eq("id", id)
                .eq("status", ErpStocktakeDO.STATUS_DRAFT)
                .set("status", ErpStocktakeDO.STATUS_DONE)
                .set("done_time", now)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的盘点单可以完成盘点，当前状态: " + latestStatusForUpdate(id));
        }
        for (ErpStocktakeItemDO item : items) {
            BigDecimal diff = nvl(item.getDiffQty());
            if (diff.compareTo(BigDecimal.ZERO) > 0) {
                inventoryService.stockIn(stocktake.getWarehouseId(), item.getMaterialId(), diff,
                        "STOCKTAKE", stocktake.getId(), "盘盈入库 " + stocktake.getStocktakeNo(), operator);
            } else if (diff.compareTo(BigDecimal.ZERO) < 0) {
                inventoryService.stockOut(stocktake.getWarehouseId(), item.getMaterialId(), diff.abs(),
                        "STOCKTAKE", stocktake.getId(), "盘亏出库 " + stocktake.getStocktakeNo(), operator);
            }
        }
        stocktake.setStatus(ErpStocktakeDO.STATUS_DONE);
        stocktake.setDoneTime(now);
        stocktake.setUpdateTime(now);
        return new ErpStocktakeDetail(stocktake, items);
    }

    @Override
    public ErpStocktakeDO cancel(Long id) {
        ErpStocktakeDO stocktake = requireStocktake(id);
        if (!ErpStocktakeDO.STATUS_DRAFT.equals(stocktake.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的盘点单可以取消，当前状态: " + stocktake.getStatus());
        }
        Date now = new Date();
        int updated = stocktakeMapper.update(null, new UpdateWrapper<ErpStocktakeDO>()
                .eq("id", id)
                .eq("status", ErpStocktakeDO.STATUS_DRAFT)
                .set("status", ErpStocktakeDO.STATUS_CANCELLED)
                .set("update_time", now));
        if (updated == 0) {
            throw new ErpBusinessException("仅草稿状态的盘点单可以取消，当前状态: " + latestStatusForUpdate(id));
        }
        stocktake.setStatus(ErpStocktakeDO.STATUS_CANCELLED);
        stocktake.setUpdateTime(now);
        return stocktake;
    }

    @Override
    @Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)
    public boolean delete(Long id) {
        ErpStocktakeDO stocktake = requireStocktake(id);
        if (!ErpStocktakeDO.STATUS_DRAFT.equals(stocktake.getStatus())) {
            throw new ErpBusinessException("仅草稿状态的盘点单可以删除，当前状态: " + stocktake.getStatus());
        }
        int deleted = stocktakeMapper.delete(new QueryWrapper<ErpStocktakeDO>()
                .eq("id", id).eq("status", ErpStocktakeDO.STATUS_DRAFT));
        if (deleted == 0) {
            throw new ErpBusinessException("仅草稿状态的盘点单可以删除，当前状态: " + latestStatusForUpdate(id));
        }
        itemMapper.delete(new QueryWrapper<ErpStocktakeItemDO>().eq("stocktake_id", id));
        return true;
    }


    /** 锁定读最新状态（避免 REPEATABLE_READ 旧快照读出过期状态用于报错文案）。 */
    private String latestStatusForUpdate(Long id) {
        ErpStocktakeDO latest = stocktakeMapper.selectOne(new QueryWrapper<ErpStocktakeDO>().eq("id", id).last("FOR UPDATE"));
        if (latest == null) {
            throw new ErpBusinessException(404, "盘点单不存在: " + id);
        }
        return latest.getStatus();
    }

    private ErpStocktakeDO requireStocktake(Long id) {
        if (id == null) {
            throw new ErpBusinessException("盘点单 ID 不能为空");
        }
        ErpStocktakeDO stocktake = stocktakeMapper.selectById(id);
        if (stocktake == null) {
            throw new ErpBusinessException(404, "盘点单不存在: " + id);
        }
        return stocktake;
    }

    private static BigDecimal nvl(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
