package com.zifang.z.erp.web.api.dto;

import com.zifang.z.erp.core.domain.entity.ErpPurchaseReturnDO;
import com.zifang.z.erp.core.service.ErpOrderItemCommand;

import java.util.List;

/**
 * 新建采购退货单请求体：单头 + 明细.
 */
public class ErpPurchaseReturnCreateRequest {

    private ErpPurchaseReturnDO order;
    private List<ErpOrderItemCommand> items;

    public ErpPurchaseReturnDO getOrder() { return order; }
    public void setOrder(ErpPurchaseReturnDO order) { this.order = order; }
    public List<ErpOrderItemCommand> getItems() { return items; }
    public void setItems(List<ErpOrderItemCommand> items) { this.items = items; }
}
