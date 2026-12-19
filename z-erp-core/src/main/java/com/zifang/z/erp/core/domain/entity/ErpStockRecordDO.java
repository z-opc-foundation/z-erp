package com.zifang.z.erp.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizModel;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * ERP 出入库流水（每次库存变动一条，记录变动前后数量与来源单据）.
 */
@BizModel(name = "z_erp_stock_record", module = "z-erp", description = "ERP 出入库流水")
@TableName("z_erp_stock_record")
public class ErpStockRecordDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @BizField(name = "主键ID", type = BizField.FieldType.INTEGER)
    private Long id;

    @BizField(name = "仓库ID", type = BizField.FieldType.INTEGER, required = true)
    private Long warehouseId;

    @BizField(name = "物料ID", type = BizField.FieldType.INTEGER, required = true)
    private Long materialId;

    /** IN|OUT */
    @BizField(name = "出入库类型", type = BizField.FieldType.STRING, required = true)
    private String recordType;

    @BizField(name = "数量", type = BizField.FieldType.DECIMAL, required = true)
    private BigDecimal quantity;

    @BizField(name = "变动前数量", type = BizField.FieldType.DECIMAL)
    private BigDecimal beforeQty;

    @BizField(name = "变动后数量", type = BizField.FieldType.DECIMAL)
    private BigDecimal afterQty;

    /** 来源类型 PURCHASE|SALE|ADJUST|PURCHASE_RETURN|SALE_RETURN|TRANSFER|STOCKTAKE */
    @BizField(name = "来源类型", type = BizField.FieldType.STRING)
    private String refType;

    @BizField(name = "来源单据ID", type = BizField.FieldType.INTEGER)
    private Long refId;

    @BizField(name = "备注", type = BizField.FieldType.TEXT)
    private String remark;

    @BizField(name = "操作人", type = BizField.FieldType.STRING)
    private String operator;

    @BizField(name = "创建时间", type = BizField.FieldType.DATETIME)
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
    public Long getMaterialId() { return materialId; }
    public void setMaterialId(Long materialId) { this.materialId = materialId; }
    public String getRecordType() { return recordType; }
    public void setRecordType(String recordType) { this.recordType = recordType; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getBeforeQty() { return beforeQty; }
    public void setBeforeQty(BigDecimal beforeQty) { this.beforeQty = beforeQty; }
    public BigDecimal getAfterQty() { return afterQty; }
    public void setAfterQty(BigDecimal afterQty) { this.afterQty = afterQty; }
    public String getRefType() { return refType; }
    public void setRefType(String refType) { this.refType = refType; }
    public Long getRefId() { return refId; }
    public void setRefId(Long refId) { this.refId = refId; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
