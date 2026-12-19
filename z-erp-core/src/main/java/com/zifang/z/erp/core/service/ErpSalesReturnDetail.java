package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpSalesReturnDO;
import com.zifang.z.erp.core.domain.entity.ErpSalesReturnItemDO;

import java.util.List;

/**
 * 销售退货单详情 = 单据头 + 明细.
 */
public class ErpSalesReturnDetail {

    private ErpSalesReturnDO order;
    private List<ErpSalesReturnItemDO> items;

    public ErpSalesReturnDetail() {
    }

    public ErpSalesReturnDetail(ErpSalesReturnDO order, List<ErpSalesReturnItemDO> items) {
        this.order = order;
        this.items = items;
    }

    public ErpSalesReturnDO getOrder() { return order; }
    public void setOrder(ErpSalesReturnDO order) { this.order = order; }
    public List<ErpSalesReturnItemDO> getItems() { return items; }
    public void setItems(List<ErpSalesReturnItemDO> items) { this.items = items; }
}
