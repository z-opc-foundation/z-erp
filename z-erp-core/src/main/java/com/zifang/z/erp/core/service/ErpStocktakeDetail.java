package com.zifang.z.erp.core.service;

import com.zifang.z.erp.core.domain.entity.ErpStocktakeDO;
import com.zifang.z.erp.core.domain.entity.ErpStocktakeItemDO;

import java.util.List;

/**
 * 库存盘点单详情 = 单据头 + 明细.
 */
public class ErpStocktakeDetail {

    private ErpStocktakeDO stocktake;
    private List<ErpStocktakeItemDO> items;

    public ErpStocktakeDetail() {
    }

    public ErpStocktakeDetail(ErpStocktakeDO stocktake, List<ErpStocktakeItemDO> items) {
        this.stocktake = stocktake;
        this.items = items;
    }

    public ErpStocktakeDO getStocktake() { return stocktake; }
    public void setStocktake(ErpStocktakeDO stocktake) { this.stocktake = stocktake; }
    public List<ErpStocktakeItemDO> getItems() { return items; }
    public void setItems(List<ErpStocktakeItemDO> items) { this.items = items; }
}
