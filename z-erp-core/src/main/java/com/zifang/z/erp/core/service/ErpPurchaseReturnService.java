package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpPurchaseReturnDO;

import java.util.List;

/**
 * 采购退货服务：退货单(DRAFT) -> 退货出库(RETURNED，扣库存) / 取消(CANCELLED).
 */
public interface ErpPurchaseReturnService {

    List<ErpPurchaseReturnDO> list(String keyword, Long supplierId, String status);

    ErpPurchaseReturnDetail getById(Long id);

    /** 新建退货单（DRAFT），自动汇总金额与单号. */
    ErpPurchaseReturnDetail create(ErpPurchaseReturnDO order, List<ErpOrderItemCommand> items);

    /** 退货出库：DRAFT -> RETURNED，逐条明细从仓库扣减库存并写 OUT 流水（事务，不足整体回滚）. */
    ErpPurchaseReturnDetail returnOut(Long id, String operator);

    /** 取消：仅 DRAFT 可取消. */
    ErpPurchaseReturnDO cancel(Long id);

    /** 删除：仅 DRAFT 可删除（连同明细）. */
    boolean delete(Long id);
}
