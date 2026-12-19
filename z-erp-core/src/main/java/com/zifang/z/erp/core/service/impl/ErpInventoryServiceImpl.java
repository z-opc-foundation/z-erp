package com.zifang.z.erp.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import com.zifang.z.erp.core.domain.entity.ErpInventoryDO;
import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;
import com.zifang.z.erp.core.domain.entity.ErpStockRecordDO;
import com.zifang.z.erp.core.domain.mapper.ErpInventoryMapper;
import com.zifang.z.erp.core.domain.mapper.ErpMaterialMapper;
import com.zifang.z.erp.core.domain.mapper.ErpStockRecordMapper;
import com.zifang.z.erp.core.domain.mapper.ErpWarehouseMapper;
import com.zifang.z.erp.core.service.ErpInventoryService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 库存服务实现：入库/出库均写库存流水并维护 beforeQty/afterQty.
 */
@Service
public class ErpInventoryServiceImpl implements ErpInventoryService {

    @Resource
    private ErpInventoryMapper inventoryMapper;
    @Resource
    private ErpStockRecordMapper stockRecordMapper;
    @Resource
    private ErpWarehouseMapper warehouseMapper;
    @Resource
    private ErpMaterialMapper materialMapper;

    @Override
    public List<ErpInventoryDO> list(Long warehouseId, Long materialId, String keyword) {
        QueryWrapper<ErpInventoryDO> qw = new QueryWrapper<>();
        if (warehouseId != null) {
            qw.eq("warehouse_id", warehouseId);
        }
        if (materialId != null) {
            qw.eq("material_id", materialId);
        }
        if (StringUtils.hasText(keyword)) {
            List<Long> materialIds = materialMapper.selectList(new QueryWrapper<ErpMaterialDO>()
                            .like("code", keyword).or().like("name", keyword))
                    .stream().map(ErpMaterialDO::getId).toList();
            if (materialIds.isEmpty()) {
                return List.of();
            }
            qw.in("material_id", materialIds);
        }
        qw.orderByDesc("id");
        return inventoryMapper.selectList(qw);
    }

    @Override
    public ErpInventoryDO getByWarehouseAndMaterial(Long warehouseId, Long materialId) {
        if (warehouseId == null || materialId == null) {
            return null;
        }
        return inventoryMapper.selectOne(new QueryWrapper<ErpInventoryDO>()
                .eq("warehouse_id", warehouseId).eq("material_id", materialId).last("LIMIT 1"));
    }

    @Override
    public ErpInventoryDO stockIn(Long warehouseId, Long materialId, BigDecimal quantity,
                                  String refType, Long refId, String remark, String operator) {
        validateStockArgs(warehouseId, materialId, quantity);
        return doStockChange(warehouseId, materialId, quantity, "IN", refType, refId, remark, operator);
    }

    @Override
    public ErpInventoryDO stockOut(Long warehouseId, Long materialId, BigDecimal quantity,
                                   String refType, Long refId, String remark, String operator) {
        validateStockArgs(warehouseId, materialId, quantity);
        ErpInventoryDO inv = getByWarehouseAndMaterial(warehouseId, materialId);
        BigDecimal current = inv == null ? BigDecimal.ZERO : nvl(inv.getQuantity());
        if (current.compareTo(quantity) < 0) {
            ErpMaterialDO material = materialMapper.selectById(materialId);
            String label = material == null ? String.valueOf(materialId) : material.getName();
            throw new ErpBusinessException("库存不足：物料[" + label + "] 当前库存 " + current.stripTrailingZeros().toPlainString()
                    + "，本次需要 " + quantity.stripTrailingZeros().toPlainString());
        }
        return doStockChange(warehouseId, materialId, quantity, "OUT", refType, refId, remark, operator);
    }

    private ErpInventoryDO doStockChange(Long warehouseId, Long materialId, BigDecimal quantity, String recordType,
                                         String refType, Long refId, String remark, String operator) {
        ErpInventoryDO inv = getByWarehouseAndMaterial(warehouseId, materialId);
        Date now = new Date();
        BigDecimal before = inv == null ? BigDecimal.ZERO : nvl(inv.getQuantity());
        BigDecimal after = "IN".equals(recordType) ? before.add(quantity) : before.subtract(quantity);

        if (inv == null) {
            inv = new ErpInventoryDO();
            inv.setWarehouseId(warehouseId);
            inv.setMaterialId(materialId);
            inv.setQuantity(after);
            inv.setCreateTime(now);
            inv.setUpdateTime(now);
            inventoryMapper.insert(inv);
        } else {
            inv.setQuantity(after);
            inv.setUpdateTime(now);
            inventoryMapper.updateById(inv);
        }

        ErpStockRecordDO record = new ErpStockRecordDO();
        record.setWarehouseId(warehouseId);
        record.setMaterialId(materialId);
        record.setRecordType(recordType);
        record.setQuantity(quantity);
        record.setBeforeQty(before);
        record.setAfterQty(after);
        record.setRefType(refType);
        record.setRefId(refId);
        record.setRemark(remark);
        record.setOperator(operator);
        record.setCreateTime(now);
        stockRecordMapper.insert(record);

        return inv;
    }

    private void validateStockArgs(Long warehouseId, Long materialId, BigDecimal quantity) {
        if (warehouseId == null) {
            throw new ErpBusinessException("仓库 ID 不能为空");
        }
        if (materialId == null) {
            throw new ErpBusinessException("物料 ID 不能为空");
        }
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ErpBusinessException("数量必须大于 0");
        }
        if (warehouseMapper.selectById(warehouseId) == null) {
            throw new ErpBusinessException(404, "仓库不存在: " + warehouseId);
        }
        if (materialMapper.selectById(materialId) == null) {
            throw new ErpBusinessException(404, "物料不存在: " + materialId);
        }
    }

    @Override
    public List<ErpStockRecordDO> records(Long warehouseId, Long materialId, String recordType) {
        QueryWrapper<ErpStockRecordDO> qw = new QueryWrapper<>();
        if (warehouseId != null) {
            qw.eq("warehouse_id", warehouseId);
        }
        if (materialId != null) {
            qw.eq("material_id", materialId);
        }
        if (StringUtils.hasText(recordType)) {
            qw.eq("record_type", recordType);
        }
        qw.orderByDesc("id");
        return stockRecordMapper.selectList(qw);
    }

    private static BigDecimal nvl(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
