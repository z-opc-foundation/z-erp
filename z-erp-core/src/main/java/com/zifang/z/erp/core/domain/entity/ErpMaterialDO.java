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
 * ERP 物料.
 */
@BizModel(name = "z_erp_material", module = "z-erp", description = "ERP 物料")
@TableName("z_erp_material")
public class ErpMaterialDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @BizField(name = "主键ID", type = BizField.FieldType.INTEGER)
    private Long id;

    @BizField(name = "物料编码", type = BizField.FieldType.STRING, required = true)
    private String code;

    @BizField(name = "物料名称", type = BizField.FieldType.STRING, required = true)
    private String name;

    @BizField(name = "分类", type = BizField.FieldType.STRING)
    private String category;

    @BizField(name = "规格", type = BizField.FieldType.STRING)
    private String spec;

    @BizField(name = "单位", type = BizField.FieldType.STRING)
    private String unit;

    /** 参考售价 */
    @BizField(name = "参考售价", type = BizField.FieldType.DECIMAL)
    private BigDecimal price;

    /** 参考成本 */
    @BizField(name = "参考成本", type = BizField.FieldType.DECIMAL)
    private BigDecimal costPrice;

    /** 安全库存 */
    @BizField(name = "安全库存", type = BizField.FieldType.DECIMAL)
    private BigDecimal safetyStock;

    /** 状态 ENABLED|DISABLED */
    @BizField(name = "状态", type = BizField.FieldType.STRING)
    private String status;

    @BizField(name = "备注", type = BizField.FieldType.TEXT)
    private String remark;

    @BizField(name = "创建时间", type = BizField.FieldType.DATETIME)
    private Date createTime;

    @BizField(name = "更新时间", type = BizField.FieldType.DATETIME)
    private Date updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSpec() { return spec; }
    public void setSpec(String spec) { this.spec = spec; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getCostPrice() { return costPrice; }
    public void setCostPrice(BigDecimal costPrice) { this.costPrice = costPrice; }
    public BigDecimal getSafetyStock() { return safetyStock; }
    public void setSafetyStock(BigDecimal safetyStock) { this.safetyStock = safetyStock; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}
