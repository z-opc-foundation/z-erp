package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpSalesOrderDO;

import java.util.List;

/**
 * 销售单服务：下单(DRAFT) -> 发货出库(SHIPPED) / 取消(CANCELLED).
 */
public interface ErpSalesOrderService {

    List<ErpSalesOrderDO> list(String keyword, String customerName, String status);

    ErpSalesOrderDetail getById(Long id);

    /** 新建销售单（DRAFT），自动汇总金额与单号. */
    ErpSalesOrderDetail create(ErpSalesOrderDO order, List<ErpOrderItemCommand> items);

    /** 发货出库：DRAFT -> SHIPPED，校验库存充足后逐条扣减并写 OUT 流水（事务，不足则整体回滚）. */
    ErpSalesOrderDetail ship(Long id, String operator);

    /** 取消：仅 DRAFT 可取消. */
    ErpSalesOrderDO cancel(Long id);

    /** 删除：仅 DRAFT 可删除（连同明细）. */
    boolean delete(Long id);
}
