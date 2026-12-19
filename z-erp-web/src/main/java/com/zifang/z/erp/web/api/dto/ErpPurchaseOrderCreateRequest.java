package com.zifang.z.erp.web.api.dto;

import com.zifang.z.erp.core.domain.entity.ErpPurchaseOrderDO;
import com.zifang.z.erp.core.service.ErpOrderItemCommand;

import java.util.List;

/**
 * 新建采购单请求体：单头 + 明细.
 */
public class ErpPurchaseOrderCreateRequest {

    private ErpPurchaseOrderDO order;
    private List<ErpOrderItemCommand> items;

    public ErpPurchaseOrderDO getOrder() { return order; }
    public void setOrder(ErpPurchaseOrderDO order) { this.order = order; }
    public List<ErpOrderItemCommand> getItems() { return items; }
    public void setItems(List<ErpOrderItemCommand> items) { this.items = items; }
}
