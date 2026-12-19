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
 * ERP 采购单.
 */
@BizModel(name = "z_erp_purchase_order", module = "z-erp", description = "ERP 采购单")
@TableName("z_erp_purchase_order")
public class ErpPurchaseOrderDO implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_RECEIVED = "RECEIVED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    @TableId(type = IdType.AUTO)
    @BizField(name = "主键ID", type = BizField.FieldType.INTEGER)
    private Long id;

    @BizField(name = "采购单号", type = BizField.FieldType.STRING, required = true)
    private String orderNo;

    @BizField(name = "供应商ID", type = BizField.FieldType.INTEGER, required = true)
    private Long supplierId;

    @BizField(name = "收货仓库ID", type = BizField.FieldType.INTEGER, required = true)
    private Long warehouseId;

    /** 状态 DRAFT|RECEIVED|CANCELLED */
    @BizField(name = "状态", type = BizField.FieldType.STRING)
    private String status;

    @BizField(name = "总金额", type = BizField.FieldType.DECIMAL)
    private BigDecimal totalAmount;

    @BizField(name = "备注", type = BizField.FieldType.TEXT)
    private String remark;

    @BizField(name = "创建人", type = BizField.FieldType.STRING)
    private String owner;

    @BizField(name = "收货时间", type = BizField.FieldType.DATETIME)
    private Date receivedTime;

    @BizField(name = "创建时间", type = BizField.FieldType.DATETIME)
    private Date createTime;

    @BizField(name = "更新时间", type = BizField.FieldType.DATETIME)
    private Date updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }
    public Date getReceivedTime() { return receivedTime; }
    public void setReceivedTime(Date receivedTime) { this.receivedTime = receivedTime; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}
