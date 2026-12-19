package com.zifang.z.erp.web.api.dto;

import com.zifang.z.erp.core.service.ErpStocktakeItemCommand;

import java.util.List;

/**
 * 盘点单录入实盘数请求体.
 */
public class ErpStocktakeItemsRequest {

    private List<ErpStocktakeItemCommand> items;

    public List<ErpStocktakeItemCommand> getItems() { return items; }
    public void setItems(List<ErpStocktakeItemCommand> items) { this.items = items; }
}
