package com.zifang.z.erp.web.api.dto;

import com.zifang.z.erp.core.domain.entity.ErpStockTransferDO;
import com.zifang.z.erp.core.service.ErpOrderItemCommand;

import java.util.List;

/**
 * 新建库存调拨单请求体：单头 + 明细.
 */
public class ErpStockTransferCreateRequest {

    private ErpStockTransferDO transfer;
    private List<ErpOrderItemCommand> items;

    public ErpStockTransferDO getTransfer() { return transfer; }
    public void setTransfer(ErpStockTransferDO transfer) { this.transfer = transfer; }
    public List<ErpOrderItemCommand> getItems() { return items; }
    public void setItems(List<ErpOrderItemCommand> items) { this.items = items; }
}
