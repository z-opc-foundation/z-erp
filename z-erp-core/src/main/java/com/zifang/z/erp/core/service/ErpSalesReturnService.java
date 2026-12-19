package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpSalesReturnDO;

import java.util.List;

/**
 * 销售退货服务：退货单(DRAFT) -> 退货入库(RETURNED，加库存) / 取消(CANCELLED).
 */
public interface ErpSalesReturnService {

    List<ErpSalesReturnDO> list(String keyword, String customerName, String status);

    ErpSalesReturnDetail getById(Long id);

    /** 新建退货单（DRAFT），自动汇总金额与单号. */
    ErpSalesReturnDetail create(ErpSalesReturnDO order, List<ErpOrderItemCommand> items);

    /** 退货入库：DRAFT -> RETURNED，逐条明细写入库存与 IN 流水（事务）. */
    ErpSalesReturnDetail returnIn(Long id, String operator);

    /** 取消：仅 DRAFT 可取消. */
    ErpSalesReturnDO cancel(Long id);

    /** 删除：仅 DRAFT 可删除（连同明细）. */
    boolean delete(Long id);
}
