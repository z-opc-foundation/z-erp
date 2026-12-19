package com.zifang.z.erp.web.api;

import com.zifang.util.core.meta.Result;
import com.zifang.z.erp.core.domain.entity.ErpInventoryDO;
import com.zifang.z.erp.core.domain.entity.ErpStockRecordDO;
import com.zifang.z.erp.core.service.ErpInventoryService;
import com.zifang.z.erp.web.api.dto.ErpStockChangeRequest;
import com.zifang.z.meta.api.annotation.BizApi;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizParam;
import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * ERP 库存 API：库存查询、手工出入库、库存流水.
 */
@RestController("erpInventoryController")
@RequestMapping("/api/erp/inventory")
public class InventoryController {

    @Resource
    private ErpInventoryService inventoryService;

    @GetMapping("/list")
    @BizApi(summary = "库存列表", description = "按仓库/物料/关键字筛选库存", tags = { "z-erp" })
    public Result<List<ErpInventoryDO>> list(
            @RequestParam(required = false) @BizParam(name = "warehouseId", type = BizField.FieldType.INTEGER, required = false, description = "仓库 ID", position = BizParam.Position.QUERY) Long warehouseId,
            @RequestParam(required = false) @BizParam(name = "materialId", type = BizField.FieldType.INTEGER, required = false, description = "物料 ID", position = BizParam.Position.QUERY) Long materialId,
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, required = false, description = "物料关键字", position = BizParam.Position.QUERY) String keyword) {
        return Result.success(inventoryService.list(warehouseId, materialId, keyword));
    }

    @GetMapping("/get")
    @BizApi(summary = "库存详情", description = "按仓库和物料查询库存", tags = { "z-erp" })
    public Result<ErpInventoryDO> get(
            @RequestParam @BizParam(name = "warehouseId", type = BizField.FieldType.INTEGER, description = "仓库 ID", position = BizParam.Position.QUERY) Long warehouseId,
            @RequestParam @BizParam(name = "materialId", type = BizField.FieldType.INTEGER, description = "物料 ID", position = BizParam.Position.QUERY) Long materialId) {
        return Result.success(inventoryService.getByWarehouseAndMaterial(warehouseId, materialId));
    }

    @PostMapping("/stock-in")
    @BizApi(summary = "手工入库", description = "增加库存并写一条 IN 流水", tags = { "z-erp" })
    public Result<ErpInventoryDO> stockIn(
            @RequestBody @BizParam(name = "request", type = BizField.FieldType.STRING, description = "入库请求", position = BizParam.Position.BODY) ErpStockChangeRequest request) {
        String refType = StringUtils.hasText(request.getRefType()) ? request.getRefType() : "ADJUST";
        return Result.success(inventoryService.stockIn(request.getWarehouseId(), request.getMaterialId(),
                request.getQuantity(), refType, request.getRefId(), request.getRemark(), request.getOperator()));
    }

    @PostMapping("/stock-out")
    @BizApi(summary = "手工出库", description = "校验库存充足后扣减并写一条 OUT 流水", tags = { "z-erp" })
    public Result<ErpInventoryDO> stockOut(
            @RequestBody @BizParam(name = "request", type = BizField.FieldType.STRING, description = "出库请求", position = BizParam.Position.BODY) ErpStockChangeRequest request) {
        String refType = StringUtils.hasText(request.getRefType()) ? request.getRefType() : "ADJUST";
        return Result.success(inventoryService.stockOut(request.getWarehouseId(), request.getMaterialId(),
                request.getQuantity(), refType, request.getRefId(), request.getRemark(), request.getOperator()));
    }

    @GetMapping("/records")
    @BizApi(summary = "库存流水", description = "按仓库/物料/类型筛选库存流水", tags = { "z-erp" })
    public Result<List<ErpStockRecordDO>> records(
            @RequestParam(required = false) @BizParam(name = "warehouseId", type = BizField.FieldType.INTEGER, required = false, description = "仓库 ID", position = BizParam.Position.QUERY) Long warehouseId,
            @RequestParam(required = false) @BizParam(name = "materialId", type = BizField.FieldType.INTEGER, required = false, description = "物料 ID", position = BizParam.Position.QUERY) Long materialId,
            @RequestParam(required = false) @BizParam(name = "recordType", type = BizField.FieldType.STRING, required = false, description = "流水类型 IN|OUT", position = BizParam.Position.QUERY) String recordType) {
        return Result.success(inventoryService.records(warehouseId, materialId, recordType));
    }
}
