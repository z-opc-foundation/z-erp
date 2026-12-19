package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpPurchaseReturnDO;
import com.zifang.z.erp.core.domain.entity.ErpPurchaseReturnItemDO;

import java.util.List;

/**
 * 采购退货单详情 = 单据头 + 明细.
 */
public class ErpPurchaseReturnDetail {

    private ErpPurchaseReturnDO order;
    private List<ErpPurchaseReturnItemDO> items;

    public ErpPurchaseReturnDetail() {
    }

    public ErpPurchaseReturnDetail(ErpPurchaseReturnDO order, List<ErpPurchaseReturnItemDO> items) {
        this.order = order;
        this.items = items;
    }

    public ErpPurchaseReturnDO getOrder() { return order; }
    public void setOrder(ErpPurchaseReturnDO order) { this.order = order; }
    public List<ErpPurchaseReturnItemDO> getItems() { return items; }
    public void setItems(List<ErpPurchaseReturnItemDO> items) { this.items = items; }
}
