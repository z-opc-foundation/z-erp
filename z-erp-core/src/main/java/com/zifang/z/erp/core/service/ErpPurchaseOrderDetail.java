package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpPurchaseItemDO;
import com.zifang.z.erp.core.domain.entity.ErpPurchaseOrderDO;

import java.util.List;

/**
 * 采购单详情 = 单据头 + 明细.
 */
public class ErpPurchaseOrderDetail {

    private ErpPurchaseOrderDO order;
    private List<ErpPurchaseItemDO> items;

    public ErpPurchaseOrderDetail() {
    }

    public ErpPurchaseOrderDetail(ErpPurchaseOrderDO order, List<ErpPurchaseItemDO> items) {
        this.order = order;
        this.items = items;
    }

    public ErpPurchaseOrderDO getOrder() { return order; }
    public void setOrder(ErpPurchaseOrderDO order) { this.order = order; }
    public List<ErpPurchaseItemDO> getItems() { return items; }
    public void setItems(List<ErpPurchaseItemDO> items) { this.items = items; }
}
