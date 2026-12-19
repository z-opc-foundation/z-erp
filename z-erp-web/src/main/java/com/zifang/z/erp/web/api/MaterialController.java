package com.zifang.z.erp.web.api;

import com.zifang.util.core.meta.Result;
import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;
import com.zifang.z.erp.core.service.ErpMaterialService;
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
 * ERP 物料 API.
 */
@RestController("erpMaterialController")
@RequestMapping("/api/erp/material")
public class MaterialController {

    @Resource
    private ErpMaterialService materialService;

    @GetMapping("/list")
    @BizApi(summary = "物料列表", description = "按关键字/分类/状态筛选物料", tags = { "z-erp" })
    public Result<List<ErpMaterialDO>> list(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, required = false, description = "关键字", position = BizParam.Position.QUERY) String keyword,
            @RequestParam(required = false) @BizParam(name = "category", type = BizField.FieldType.STRING, required = false, description = "分类", position = BizParam.Position.QUERY) String category,
            @RequestParam(required = false) @BizParam(name = "status", type = BizField.FieldType.STRING, required = false, description = "状态", position = BizParam.Position.QUERY) String status) {
        return Result.success(materialService.list(keyword, category, status));
    }

    @GetMapping("/get")
    @BizApi(summary = "物料详情", description = "按 ID 查询物料", tags = { "z-erp" })
    public Result<ErpMaterialDO> get(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "物料 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(materialService.getById(id));
    }

    @PostMapping("/add")
    @BizApi(summary = "新建物料", description = "新建物料", tags = { "z-erp" })
    public Result<ErpMaterialDO> add(
            @RequestBody @BizParam(name = "material", type = BizField.FieldType.STRING, description = "物料信息", position = BizParam.Position.BODY) ErpMaterialDO material) {
        return Result.success(materialService.create(material));
    }

    @PostMapping("/update")
    @BizApi(summary = "更新物料", description = "按 ID 更新物料", tags = { "z-erp" })
    public Result<ErpMaterialDO> update(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "物料 ID", position = BizParam.Position.QUERY) Long id,
            @RequestBody @BizParam(name = "material", type = BizField.FieldType.STRING, description = "物料信息", position = BizParam.Position.BODY) ErpMaterialDO material) {
        return Result.success(materialService.update(id, material));
    }

    @PostMapping("/delete")
    @BizApi(summary = "删除物料", description = "按 ID 删除物料", tags = { "z-erp" })
    public Result<Boolean> delete(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "物料 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(materialService.delete(id));
    }
}
