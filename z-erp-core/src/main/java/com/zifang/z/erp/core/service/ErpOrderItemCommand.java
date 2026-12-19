package com.zifang.z.erp.core.service;

import java.math.BigDecimal;

/**
 * 采购/销售单条目入参（下单时提交的明细）.
 */
public class ErpOrderItemCommand {

    private Long materialId;
    private BigDecimal quantity;
    private BigDecimal unitPrice;

    public Long getMaterialId() { return materialId; }
    public void setMaterialId(Long materialId) { this.materialId = materialId; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
}
