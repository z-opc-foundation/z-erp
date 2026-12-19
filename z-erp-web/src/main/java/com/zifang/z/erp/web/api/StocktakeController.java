package com.zifang.z.erp.web.api;

import com.zifang.util.core.meta.Result;
import com.zifang.z.erp.core.domain.entity.ErpStocktakeDO;
import com.zifang.z.erp.core.service.ErpStocktakeDetail;
import com.zifang.z.erp.core.service.ErpStocktakeService;
import com.zifang.z.erp.web.api.dto.ErpStocktakeCreateRequest;
import com.zifang.z.erp.web.api.dto.ErpStocktakeItemsRequest;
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
 * ERP 库存盘点 API：账面快照 + 实盘录入 + 差异调整.
 */
@RestController("erpStocktakeController")
@RequestMapping("/api/erp/stocktake")
public class StocktakeController {

    @Resource
    private ErpStocktakeService stocktakeService;

    @GetMapping("/list")
    @BizApi(summary = "库存盘点单列表", description = "按关键字/仓库/状态筛选盘点单", tags = { "z-erp" })
    public Result<List<ErpStocktakeDO>> list(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, required = false, description = "关键字", position = BizParam.Position.QUERY) String keyword,
            @RequestParam(required = false) @BizParam(name = "warehouseId", type = BizField.FieldType.INTEGER, required = false, description = "仓库 ID", position = BizParam.Position.QUERY) Long warehouseId,
            @RequestParam(required = false) @BizParam(name = "status", type = BizField.FieldType.STRING, required = false, description = "状态", position = BizParam.Position.QUERY) String status) {
        return Result.success(stocktakeService.list(keyword, warehouseId, status));
    }

    @GetMapping("/get")
    @BizApi(summary = "库存盘点单详情", description = "按 ID 查询盘点单（含明细）", tags = { "z-erp" })
    public Result<ErpStocktakeDetail> get(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "盘点单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(stocktakeService.getById(id));
    }

    @PostMapping("/add")
    @BizApi(summary = "新建库存盘点单", description = "按仓库当前库存生成盘点明细（DRAFT）", tags = { "z-erp" })
    public Result<ErpStocktakeDetail> add(
            @RequestBody @BizParam(name = "request", type = BizField.FieldType.STRING, description = "盘点单与可选明细", position = BizParam.Position.BODY) ErpStocktakeCreateRequest request) {
        return Result.success(stocktakeService.create(request.getStocktake(), request.getItems()));
    }

    @PostMapping("/update-items")
    @BizApi(summary = "录入实盘数", description = "仅 DRAFT 可改，同步刷新差异数量", tags = { "z-erp" })
    public Result<ErpStocktakeDetail> updateItems(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "盘点单 ID", position = BizParam.Position.QUERY) Long id,
            @RequestBody @BizParam(name = "request", type = BizField.FieldType.STRING, description = "实盘明细", position = BizParam.Position.BODY) ErpStocktakeItemsRequest request) {
        return Result.success(stocktakeService.updateItems(id, request.getItems()));
    }

    @PostMapping("/complete")
    @BizApi(summary = "完成库存盘点", description = "DRAFT -> DONE，按差异盘盈入库/盘亏出库并写 STOCKTAKE 流水", tags = { "z-erp" })
    public Result<ErpStocktakeDetail> complete(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "盘点单 ID", position = BizParam.Position.QUERY) Long id,
            @RequestParam(required = false) @BizParam(name = "operator", type = BizField.FieldType.STRING, required = false, description = "操作人", position = BizParam.Position.QUERY) String operator) {
        return Result.success(stocktakeService.complete(id, operator));
    }

    @PostMapping("/cancel")
    @BizApi(summary = "取消库存盘点单", description = "仅 DRAFT 可取消", tags = { "z-erp" })
    public Result<ErpStocktakeDO> cancel(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "盘点单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(stocktakeService.cancel(id));
    }

    @PostMapping("/delete")
    @BizApi(summary = "删除库存盘点单", description = "仅 DRAFT 可删除（连同明细）", tags = { "z-erp" })
    public Result<Boolean> delete(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "盘点单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(stocktakeService.delete(id));
    }
}
