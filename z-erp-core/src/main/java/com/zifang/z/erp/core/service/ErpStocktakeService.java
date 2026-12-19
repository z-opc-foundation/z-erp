package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpStocktakeDO;

import java.util.List;

/**
 * 库存盘点服务：盘点单(DRAFT) -> 录入实盘 -> 完成盘点(DONE，盘盈入库/盘亏出库) / 取消(CANCELLED).
 */
public interface ErpStocktakeService {

    List<ErpStocktakeDO> list(String keyword, Long warehouseId, String status);

    ErpStocktakeDetail getById(Long id);

    /**
     * 新建盘点单（DRAFT）：按仓库当前库存快照生成明细（bookQty=账面数）；
     * 若 items 非空则按传入物料生成（bookQty 仍取当前库存），实盘数缺省等于账面数.
     */
    ErpStocktakeDetail create(ErpStocktakeDO stocktake, List<ErpStocktakeItemCommand> items);

    /** 录入/更新实盘数（仅 DRAFT 可改），同步刷新 diffQty. */
    ErpStocktakeDetail updateItems(Long id, List<ErpStocktakeItemCommand> items);

    /** 完成盘点：DRAFT -> DONE，按 diff 盘盈 stockIn / 盘亏 stockOut（STOCKTAKE 流水，事务）. */
    ErpStocktakeDetail complete(Long id, String operator);

    /** 取消：仅 DRAFT 可取消. */
    ErpStocktakeDO cancel(Long id);

    /** 删除：仅 DRAFT 可删除（连同明细）. */
    boolean delete(Long id);
}
