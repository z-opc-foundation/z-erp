package com.zifang.z.erp.web.api.dto;

import java.math.BigDecimal;

/**
 * 库存出入库请求体（手工调整/直接出入库）.
 */
public class ErpStockChangeRequest {

    private Long warehouseId;
    private Long materialId;
    private BigDecimal quantity;
    /** 单据来源类型，手工操作默认 ADJUST. */
    private String refType;
    private Long refId;
    private String remark;
    private String operator;

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
    public Long getMaterialId() { return materialId; }
    public void setMaterialId(Long materialId) { this.materialId = materialId; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public String getRefType() { return refType; }
    public void setRefType(String refType) { this.refType = refType; }
    public Long getRefId() { return refId; }
    public void setRefId(Long refId) { this.refId = refId; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
