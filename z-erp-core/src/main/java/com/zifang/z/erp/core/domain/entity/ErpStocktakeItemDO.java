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
 * ERP 库存盘点单明细（账面数 / 实盘数 / 差异）.
 */
@BizModel(name = "z_erp_stocktake_item", module = "z-erp", description = "ERP 库存盘点单明细")
@TableName("z_erp_stocktake_item")
public class ErpStocktakeItemDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @BizField(name = "主键ID", type = BizField.FieldType.INTEGER)
    private Long id;

    @BizField(name = "盘点单ID", type = BizField.FieldType.INTEGER, required = true)
    private Long stocktakeId;

    @BizField(name = "物料ID", type = BizField.FieldType.INTEGER, required = true)
    private Long materialId;

    @BizField(name = "账面数量", type = BizField.FieldType.DECIMAL)
    private BigDecimal bookQty;

    @BizField(name = "实盘数量", type = BizField.FieldType.DECIMAL)
    private BigDecimal actualQty;

    @BizField(name = "差异数量（实盘 - 账面）", type = BizField.FieldType.DECIMAL)
    private BigDecimal diffQty;

    @BizField(name = "创建时间", type = BizField.FieldType.DATETIME)
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getStocktakeId() { return stocktakeId; }
    public void setStocktakeId(Long stocktakeId) { this.stocktakeId = stocktakeId; }
    public Long getMaterialId() { return materialId; }
    public void setMaterialId(Long materialId) { this.materialId = materialId; }
    public BigDecimal getBookQty() { return bookQty; }
    public void setBookQty(BigDecimal bookQty) { this.bookQty = bookQty; }
    public BigDecimal getActualQty() { return actualQty; }
    public void setActualQty(BigDecimal actualQty) { this.actualQty = actualQty; }
    public BigDecimal getDiffQty() { return diffQty; }
    public void setDiffQty(BigDecimal diffQty) { this.diffQty = diffQty; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
