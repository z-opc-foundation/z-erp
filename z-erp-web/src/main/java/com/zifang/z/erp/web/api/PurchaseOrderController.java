package com.zifang.z.erp.web.api;

import com.zifang.util.core.meta.Result;
import com.zifang.z.erp.core.domain.entity.ErpPurchaseOrderDO;
import com.zifang.z.erp.core.service.ErpPurchaseOrderDetail;
import com.zifang.z.erp.core.service.ErpPurchaseOrderService;
import com.zifang.z.erp.web.api.dto.ErpPurchaseOrderCreateRequest;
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
 * ERP 采购单 API.
 */
@RestController("erpPurchaseOrderController")
@RequestMapping("/api/erp/purchase")
public class PurchaseOrderController {

    @Resource
    private ErpPurchaseOrderService purchaseOrderService;

    @GetMapping("/list")
    @BizApi(summary = "采购单列表", description = "按关键字/供应商/状态筛选采购单", tags = { "z-erp" })
    public Result<List<ErpPurchaseOrderDO>> list(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, required = false, description = "关键字", position = BizParam.Position.QUERY) String keyword,
            @RequestParam(required = false) @BizParam(name = "supplierId", type = BizField.FieldType.INTEGER, required = false, description = "供应商 ID", position = BizParam.Position.QUERY) Long supplierId,
            @RequestParam(required = false) @BizParam(name = "status", type = BizField.FieldType.STRING, required = false, description = "状态", position = BizParam.Position.QUERY) String status) {
        return Result.success(purchaseOrderService.list(keyword, supplierId, status));
    }

    @GetMapping("/get")
    @BizApi(summary = "采购单详情", description = "按 ID 查询采购单（含明细）", tags = { "z-erp" })
    public Result<ErpPurchaseOrderDetail> get(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "采购单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(purchaseOrderService.getById(id));
    }

    @PostMapping("/add")
    @BizApi(summary = "新建采购单", description = "新建采购单（DRAFT）", tags = { "z-erp" })
    public Result<ErpPurchaseOrderDetail> add(
            @RequestBody @BizParam(name = "request", type = BizField.FieldType.STRING, description = "采购单与明细", position = BizParam.Position.BODY) ErpPurchaseOrderCreateRequest request) {
        return Result.success(purchaseOrderService.create(request.getOrder(), request.getItems()));
    }

    @PostMapping("/receive")
    @BizApi(summary = "采购收货入库", description = "DRAFT -> RECEIVED，逐条明细写入库存与 IN 流水", tags = { "z-erp" })
    public Result<ErpPurchaseOrderDetail> receive(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "采购单 ID", position = BizParam.Position.QUERY) Long id,
            @RequestParam(required = false) @BizParam(name = "operator", type = BizField.FieldType.STRING, required = false, description = "操作人", position = BizParam.Position.QUERY) String operator) {
        return Result.success(purchaseOrderService.receive(id, operator));
    }

    @PostMapping("/cancel")
    @BizApi(summary = "取消采购单", description = "仅 DRAFT 可取消", tags = { "z-erp" })
    public Result<ErpPurchaseOrderDO> cancel(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "采购单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(purchaseOrderService.cancel(id));
    }

    @PostMapping("/delete")
    @BizApi(summary = "删除采购单", description = "仅 DRAFT 可删除（连同明细）", tags = { "z-erp" })
    public Result<Boolean> delete(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "采购单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(purchaseOrderService.delete(id));
    }
}
