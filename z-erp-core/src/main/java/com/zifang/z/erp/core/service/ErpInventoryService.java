package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpInventoryDO;
import com.zifang.z.erp.core.domain.entity.ErpStockRecordDO;

import java.math.BigDecimal;
import java.util.List;

/**
 * 库存服务：库存查询、入库/出库（带流水）、库存流水查询.
 */
public interface ErpInventoryService {

    /** 库存列表（按仓库/物料筛选，附物料与仓库名由前端或调用方补齐）. */
    List<ErpInventoryDO> list(Long warehouseId, Long materialId, String keyword);

    /** 查询某仓某物料库存（不存在返回 null）. */
    ErpInventoryDO getByWarehouseAndMaterial(Long warehouseId, Long materialId);

    /** 入库：增加库存并写一条 IN 流水，返回入库后的库存. */
    ErpInventoryDO stockIn(Long warehouseId, Long materialId, BigDecimal quantity,
                           String refType, Long refId, String remark, String operator);

    /** 出库：校验库存充足后扣减并写一条 OUT 流水，库存不足抛业务异常. */
    ErpInventoryDO stockOut(Long warehouseId, Long materialId, BigDecimal quantity,
                            String refType, Long refId, String remark, String operator);

    /** 库存流水列表（按仓库/物料/类型筛选，按时间/id 倒序）. */
    List<ErpStockRecordDO> records(Long warehouseId, Long materialId, String recordType);
}
