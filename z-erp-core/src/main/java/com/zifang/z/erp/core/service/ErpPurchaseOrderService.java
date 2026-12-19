package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpPurchaseOrderDO;

import java.util.List;

/**
 * 采购单服务：下单(DRAFT) -> 收货入库(RECEIVED) / 取消(CANCELLED).
 */
public interface ErpPurchaseOrderService {

    List<ErpPurchaseOrderDO> list(String keyword, Long supplierId, String status);

    ErpPurchaseOrderDetail getById(Long id);

    /** 新建采购单（DRAFT），自动汇总金额与单号. */
    ErpPurchaseOrderDetail create(ErpPurchaseOrderDO order, List<ErpOrderItemCommand> items);

    /** 收货入库：DRAFT -> RECEIVED，逐条明细写入库存与 IN 流水（事务）. */
    ErpPurchaseOrderDetail receive(Long id, String operator);

    /** 取消：仅 DRAFT 可取消. */
    ErpPurchaseOrderDO cancel(Long id);

    /** 删除：仅 DRAFT 可删除（连同明细）. */
    boolean delete(Long id);
}
