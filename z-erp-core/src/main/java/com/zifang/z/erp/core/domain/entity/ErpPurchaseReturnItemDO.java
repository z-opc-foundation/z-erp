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
 * ERP 采购退货单明细.
 */
@BizModel(name = "z_erp_purchase_return_item", module = "z-erp", description = "ERP 采购退货单明细")
@TableName("z_erp_purchase_return_item")
public class ErpPurchaseReturnItemDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @BizField(name = "主键ID", type = BizField.FieldType.INTEGER)
    private Long id;

    @BizField(name = "退货单ID", type = BizField.FieldType.INTEGER, required = true)
    private Long returnId;

    @BizField(name = "物料ID", type = BizField.FieldType.INTEGER, required = true)
    private Long materialId;

    @BizField(name = "数量", type = BizField.FieldType.DECIMAL, required = true)
    private BigDecimal quantity;

    @BizField(name = "单价", type = BizField.FieldType.DECIMAL)
    private BigDecimal unitPrice;

    @BizField(name = "小计", type = BizField.FieldType.DECIMAL)
    private BigDecimal amount;

    @BizField(name = "创建时间", type = BizField.FieldType.DATETIME)
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getReturnId() { return returnId; }
    public void setReturnId(Long returnId) { this.returnId = returnId; }
    public Long getMaterialId() { return materialId; }
    public void setMaterialId(Long materialId) { this.materialId = materialId; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
