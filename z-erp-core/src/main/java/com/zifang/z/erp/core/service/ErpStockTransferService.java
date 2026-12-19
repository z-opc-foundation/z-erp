package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpStockTransferDO;

import java.util.List;

/**
 * 库存调拨服务：调拨单(DRAFT) -> 完成调拨(DONE，源仓出库 + 目标仓入库) / 取消(CANCELLED).
 */
public interface ErpStockTransferService {

    List<ErpStockTransferDO> list(String keyword, Long fromWarehouseId, Long toWarehouseId, String status);

    ErpStockTransferDetail getById(Long id);

    /** 新建调拨单（DRAFT）. items: materialId + quantity. */
    ErpStockTransferDetail create(ErpStockTransferDO transfer, List<ErpOrderItemCommand> items);

    /** 完成调拨：DRAFT -> DONE，逐条从源仓 stockOut、入目标仓 stockIn，写两条 TRANSFER 流水（事务）. */
    ErpStockTransferDetail complete(Long id, String operator);

    /** 取消：仅 DRAFT 可取消. */
    ErpStockTransferDO cancel(Long id);

    /** 删除：仅 DRAFT 可删除（连同明细）. */
    boolean delete(Long id);
}
