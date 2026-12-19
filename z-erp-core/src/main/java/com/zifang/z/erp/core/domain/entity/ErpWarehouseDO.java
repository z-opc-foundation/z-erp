package com.zifang.z.erp.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizModel;

import java.io.Serializable;
import java.util.Date;

/**
 * ERP 仓库.
 */
@BizModel(name = "z_erp_warehouse", module = "z-erp", description = "ERP 仓库")
@TableName("z_erp_warehouse")
public class ErpWarehouseDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @BizField(name = "主键ID", type = BizField.FieldType.INTEGER)
    private Long id;

    @BizField(name = "仓库编码", type = BizField.FieldType.STRING, required = true)
    private String code;

    @BizField(name = "仓库名称", type = BizField.FieldType.STRING, required = true)
    private String name;

    @BizField(name = "位置", type = BizField.FieldType.STRING)
    private String location;

    @BizField(name = "仓管员", type = BizField.FieldType.STRING)
    private String keeper;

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
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getKeeper() { return keeper; }
    public void setKeeper(String keeper) { this.keeper = keeper; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}
