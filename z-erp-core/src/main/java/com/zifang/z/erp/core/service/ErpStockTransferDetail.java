package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpStockTransferDO;
import com.zifang.z.erp.core.domain.entity.ErpStockTransferItemDO;

import java.util.List;

/**
 * 库存调拨单详情 = 单据头 + 明细.
 */
public class ErpStockTransferDetail {

    private ErpStockTransferDO transfer;
    private List<ErpStockTransferItemDO> items;

    public ErpStockTransferDetail() {
    }

    public ErpStockTransferDetail(ErpStockTransferDO transfer, List<ErpStockTransferItemDO> items) {
        this.transfer = transfer;
        this.items = items;
    }

    public ErpStockTransferDO getTransfer() { return transfer; }
    public void setTransfer(ErpStockTransferDO transfer) { this.transfer = transfer; }
    public List<ErpStockTransferItemDO> getItems() { return items; }
    public void setItems(List<ErpStockTransferItemDO> items) { this.items = items; }
}
