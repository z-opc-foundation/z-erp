package com.zifang.z.erp.core.service;

import java.math.BigDecimal;

/**
 * 盘点明细入参（物料 + 实盘数）.
 */
public class ErpStocktakeItemCommand {

    private Long materialId;
    private BigDecimal actualQty;

    public Long getMaterialId() { return materialId; }
    public void setMaterialId(Long materialId) { this.materialId = materialId; }
    public BigDecimal getActualQty() { return actualQty; }
    public void setActualQty(BigDecimal actualQty) { this.actualQty = actualQty; }
}
