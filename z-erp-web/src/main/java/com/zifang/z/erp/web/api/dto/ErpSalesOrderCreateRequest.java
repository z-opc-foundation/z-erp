package com.zifang.z.erp.web.api.dto;

import com.zifang.z.erp.core.domain.entity.ErpSalesOrderDO;
import com.zifang.z.erp.core.service.ErpOrderItemCommand;

import java.util.List;

/**
 * 新建销售单请求体：单头 + 明细.
 */
public class ErpSalesOrderCreateRequest {

    private ErpSalesOrderDO order;
    private List<ErpOrderItemCommand> items;

    public ErpSalesOrderDO getOrder() { return order; }
    public void setOrder(ErpSalesOrderDO order) { this.order = order; }
    public List<ErpOrderItemCommand> getItems() { return items; }
    public void setItems(List<ErpOrderItemCommand> items) { this.items = items; }
}
