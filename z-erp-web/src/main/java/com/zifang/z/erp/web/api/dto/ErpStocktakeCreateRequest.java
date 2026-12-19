package com.zifang.z.erp.web.api.dto;

import com.zifang.z.erp.core.domain.entity.ErpStocktakeDO;
import com.zifang.z.erp.core.service.ErpStocktakeItemCommand;

import java.util.List;

/**
 * 新建库存盘点单请求体：单头 + 可选明细（物料 + 实盘数）.
 */
public class ErpStocktakeCreateRequest {

    private ErpStocktakeDO stocktake;
    private List<ErpStocktakeItemCommand> items;

    public ErpStocktakeDO getStocktake() { return stocktake; }
    public void setStocktake(ErpStocktakeDO stocktake) { this.stocktake = stocktake; }
    public List<ErpStocktakeItemCommand> getItems() { return items; }
    public void setItems(List<ErpStocktakeItemCommand> items) { this.items = items; }
}
