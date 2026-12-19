package com.zifang.z.erp.web.api.dto;

import com.zifang.z.erp.core.domain.entity.ErpSalesReturnDO;
import com.zifang.z.erp.core.service.ErpOrderItemCommand;

import java.util.List;

/**
 * 新建销售退货单请求体：单头 + 明细.
 */
public class ErpSalesReturnCreateRequest {

    private ErpSalesReturnDO order;
    private List<ErpOrderItemCommand> items;

    public ErpSalesReturnDO getOrder() { return order; }
    public void setOrder(ErpSalesReturnDO order) { this.order = order; }
    public List<ErpOrderItemCommand> getItems() { return items; }
    public void setItems(List<ErpOrderItemCommand> items) { this.items = items; }
}
