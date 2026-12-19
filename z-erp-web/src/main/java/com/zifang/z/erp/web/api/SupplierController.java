package com.zifang.z.erp.web.api;

import com.zifang.util.core.meta.Result;
import com.zifang.z.erp.core.domain.entity.ErpSupplierDO;
import com.zifang.z.erp.core.service.ErpSupplierService;
import com.zifang.z.meta.api.annotation.BizApi;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizParam;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * ERP 供应商 API.
 */
@RestController("erpSupplierController")
@RequestMapping("/api/erp/supplier")
public class SupplierController {

    @Resource
    private ErpSupplierService supplierService;

    @GetMapping("/list")
    @BizApi(summary = "供应商列表", description = "按关键字/状态筛选供应商", tags = { "z-erp" })
    public Result<List<ErpSupplierDO>> list(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, required = false, description = "关键字", position = BizParam.Position.QUERY) String keyword,
            @RequestParam(required = false) @BizParam(name = "status", type = BizField.FieldType.STRING, required = false, description = "状态", position = BizParam.Position.QUERY) String status) {
        return Result.success(supplierService.list(keyword, status));
    }

    @GetMapping("/get")
    @BizApi(summary = "供应商详情", description = "按 ID 查询供应商", tags = { "z-erp" })
    public Result<ErpSupplierDO> get(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "供应商 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(supplierService.getById(id));
    }

    @PostMapping("/add")
    @BizApi(summary = "新建供应商", description = "新建供应商", tags = { "z-erp" })
    public Result<ErpSupplierDO> add(
            @RequestBody @BizParam(name = "supplier", type = BizField.FieldType.STRING, description = "供应商信息", position = BizParam.Position.BODY) ErpSupplierDO supplier) {
        return Result.success(supplierService.create(supplier));
    }

    @PostMapping("/update")
    @BizApi(summary = "更新供应商", description = "按 ID 更新供应商", tags = { "z-erp" })
    public Result<ErpSupplierDO> update(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "供应商 ID", position = BizParam.Position.QUERY) Long id,
            @RequestBody @BizParam(name = "supplier", type = BizField.FieldType.STRING, description = "供应商信息", position = BizParam.Position.BODY) ErpSupplierDO supplier) {
        return Result.success(supplierService.update(id, supplier));
    }

    @PostMapping("/delete")
    @BizApi(summary = "删除供应商", description = "按 ID 删除供应商", tags = { "z-erp" })
    public Result<Boolean> delete(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "供应商 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(supplierService.delete(id));
    }
}
