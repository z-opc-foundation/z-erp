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
 * ERP 销售退货单（草稿 -> 退货入库 -> 库存增加）.
 */
@BizModel(name = "z_erp_sales_return", module = "z-erp", description = "ERP 销售退货单")
@TableName("z_erp_sales_return")
public class ErpSalesReturnDO implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_RETURNED = "RETURNED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    @TableId(type = IdType.AUTO)
    @BizField(name = "主键ID", type = BizField.FieldType.INTEGER)
    private Long id;

    @BizField(name = "退货单号", type = BizField.FieldType.STRING, required = true)
    private String returnNo;

    @BizField(name = "关联销售单ID", type = BizField.FieldType.INTEGER)
    private Long orderId;

    @BizField(name = "客户名称", type = BizField.FieldType.STRING, required = true)
    private String customerName;

    @BizField(name = "退货入库仓库ID", type = BizField.FieldType.INTEGER, required = true)
    private Long warehouseId;

    /** 状态 DRAFT|RETURNED|CANCELLED */
    @BizField(name = "状态", type = BizField.FieldType.STRING)
    private String status;

    @BizField(name = "总金额", type = BizField.FieldType.DECIMAL)
    private BigDecimal totalAmount;

    @BizField(name = "备注", type = BizField.FieldType.TEXT)
    private String remark;

    @BizField(name = "经办人", type = BizField.FieldType.STRING)
    private String owner;

    @BizField(name = "退货时间", type = BizField.FieldType.DATETIME)
    private Date returnedTime;

    @BizField(name = "创建时间", type = BizField.FieldType.DATETIME)
    private Date createTime;

    @BizField(name = "更新时间", type = BizField.FieldType.DATETIME)
    private Date updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getReturnNo() { return returnNo; }
    public void setReturnNo(String returnNo) { this.returnNo = returnNo; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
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
    public Date getReturnedTime() { return returnedTime; }
    public void setReturnedTime(Date returnedTime) { this.returnedTime = returnedTime; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}
