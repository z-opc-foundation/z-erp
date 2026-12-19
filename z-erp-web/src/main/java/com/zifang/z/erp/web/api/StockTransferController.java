package com.zifang.z.erp.web.api;

import com.zifang.util.core.meta.Result;
import com.zifang.z.erp.core.domain.entity.ErpStockTransferDO;
import com.zifang.z.erp.core.service.ErpStockTransferDetail;
import com.zifang.z.erp.core.service.ErpStockTransferService;
import com.zifang.z.erp.web.api.dto.ErpStockTransferCreateRequest;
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
 * ERP 库存调拨 API：源仓出库 + 目标仓入库.
 */
@RestController("erpStockTransferController")
@RequestMapping("/api/erp/stock-transfer")
public class StockTransferController {

    @Resource
    private ErpStockTransferService stockTransferService;

    @GetMapping("/list")
    @BizApi(summary = "库存调拨单列表", description = "按关键字/源仓/目标仓/状态筛选调拨单", tags = { "z-erp" })
    public Result<List<ErpStockTransferDO>> list(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, required = false, description = "关键字", position = BizParam.Position.QUERY) String keyword,
            @RequestParam(required = false) @BizParam(name = "fromWarehouseId", type = BizField.FieldType.INTEGER, required = false, description = "源仓库 ID", position = BizParam.Position.QUERY) Long fromWarehouseId,
            @RequestParam(required = false) @BizParam(name = "toWarehouseId", type = BizField.FieldType.INTEGER, required = false, description = "目标仓库 ID", position = BizParam.Position.QUERY) Long toWarehouseId,
            @RequestParam(required = false) @BizParam(name = "status", type = BizField.FieldType.STRING, required = false, description = "状态", position = BizParam.Position.QUERY) String status) {
        return Result.success(stockTransferService.list(keyword, fromWarehouseId, toWarehouseId, status));
    }

    @GetMapping("/get")
    @BizApi(summary = "库存调拨单详情", description = "按 ID 查询调拨单（含明细）", tags = { "z-erp" })
    public Result<ErpStockTransferDetail> get(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "调拨单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(stockTransferService.getById(id));
    }

    @PostMapping("/add")
    @BizApi(summary = "新建库存调拨单", description = "新建调拨单（DRAFT）", tags = { "z-erp" })
    public Result<ErpStockTransferDetail> add(
            @RequestBody @BizParam(name = "request", type = BizField.FieldType.STRING, description = "调拨单与明细", position = BizParam.Position.BODY) ErpStockTransferCreateRequest request) {
        return Result.success(stockTransferService.create(request.getTransfer(), request.getItems()));
    }

    @PostMapping("/complete")
    @BizApi(summary = "完成库存调拨", description = "DRAFT -> DONE，源仓出库 + 目标仓入库并写 TRANSFER 流水", tags = { "z-erp" })
    public Result<ErpStockTransferDetail> complete(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "调拨单 ID", position = BizParam.Position.QUERY) Long id,
            @RequestParam(required = false) @BizParam(name = "operator", type = BizField.FieldType.STRING, required = false, description = "操作人", position = BizParam.Position.QUERY) String operator) {
        return Result.success(stockTransferService.complete(id, operator));
    }

    @PostMapping("/cancel")
    @BizApi(summary = "取消库存调拨单", description = "仅 DRAFT 可取消", tags = { "z-erp" })
    public Result<ErpStockTransferDO> cancel(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "调拨单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(stockTransferService.cancel(id));
    }

    @PostMapping("/delete")
    @BizApi(summary = "删除库存调拨单", description = "仅 DRAFT 可删除（连同明细）", tags = { "z-erp" })
    public Result<Boolean> delete(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "调拨单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(stockTransferService.delete(id));
    }
}
