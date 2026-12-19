package com.zifang.z.erp.web.api;

import com.zifang.util.core.meta.Result;
import com.zifang.z.erp.core.domain.entity.ErpWarehouseDO;
import com.zifang.z.erp.core.service.ErpWarehouseService;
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
 * ERP 仓库 API.
 */
@RestController("erpWarehouseController")
@RequestMapping("/api/erp/warehouse")
public class WarehouseController {

    @Resource
    private ErpWarehouseService warehouseService;

    @GetMapping("/list")
    @BizApi(summary = "仓库列表", description = "按关键字/状态筛选仓库", tags = { "z-erp" })
    public Result<List<ErpWarehouseDO>> list(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, required = false, description = "关键字", position = BizParam.Position.QUERY) String keyword,
            @RequestParam(required = false) @BizParam(name = "status", type = BizField.FieldType.STRING, required = false, description = "状态", position = BizParam.Position.QUERY) String status) {
        return Result.success(warehouseService.list(keyword, status));
    }

    @GetMapping("/get")
    @BizApi(summary = "仓库详情", description = "按 ID 查询仓库", tags = { "z-erp" })
    public Result<ErpWarehouseDO> get(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "仓库 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(warehouseService.getById(id));
    }

    @PostMapping("/add")
    @BizApi(summary = "新建仓库", description = "新建仓库", tags = { "z-erp" })
    public Result<ErpWarehouseDO> add(
            @RequestBody @BizParam(name = "warehouse", type = BizField.FieldType.STRING, description = "仓库信息", position = BizParam.Position.BODY) ErpWarehouseDO warehouse) {
        return Result.success(warehouseService.create(warehouse));
    }

    @PostMapping("/update")
    @BizApi(summary = "更新仓库", description = "按 ID 更新仓库", tags = { "z-erp" })
    public Result<ErpWarehouseDO> update(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "仓库 ID", position = BizParam.Position.QUERY) Long id,
            @RequestBody @BizParam(name = "warehouse", type = BizField.FieldType.STRING, description = "仓库信息", position = BizParam.Position.BODY) ErpWarehouseDO warehouse) {
        return Result.success(warehouseService.update(id, warehouse));
    }

    @PostMapping("/delete")
    @BizApi(summary = "删除仓库", description = "按 ID 删除仓库", tags = { "z-erp" })
    public Result<Boolean> delete(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "仓库 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(warehouseService.delete(id));
    }
}
