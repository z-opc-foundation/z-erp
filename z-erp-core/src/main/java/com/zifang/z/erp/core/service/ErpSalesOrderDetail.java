package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpSalesItemDO;
import com.zifang.z.erp.core.domain.entity.ErpSalesOrderDO;

import java.util.List;

/**
 * 销售单详情 = 单据头 + 明细.
 */
public class ErpSalesOrderDetail {

    private ErpSalesOrderDO order;
    private List<ErpSalesItemDO> items;

    public ErpSalesOrderDetail() {
    }

    public ErpSalesOrderDetail(ErpSalesOrderDO order, List<ErpSalesItemDO> items) {
        this.order = order;
        this.items = items;
    }

    public ErpSalesOrderDO getOrder() { return order; }
    public void setOrder(ErpSalesOrderDO order) { this.order = order; }
    public List<ErpSalesItemDO> getItems() { return items; }
    public void setItems(List<ErpSalesItemDO> items) { this.items = items; }
}
