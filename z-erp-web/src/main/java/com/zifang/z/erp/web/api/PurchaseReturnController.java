package com.zifang.z.erp.web.api;

import com.zifang.util.core.meta.Result;
import com.zifang.z.erp.core.domain.entity.ErpPurchaseReturnDO;
import com.zifang.z.erp.core.service.ErpPurchaseReturnDetail;
import com.zifang.z.erp.core.service.ErpPurchaseReturnService;
import com.zifang.z.erp.web.api.dto.ErpPurchaseReturnCreateRequest;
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
 * ERP 采购退货 API：退货出库扣减库存.
 */
@RestController("erpPurchaseReturnController")
@RequestMapping("/api/erp/purchase-return")
public class PurchaseReturnController {

    @Resource
    private ErpPurchaseReturnService purchaseReturnService;

    @GetMapping("/list")
    @BizApi(summary = "采购退货单列表", description = "按关键字/供应商/状态筛选采购退货单", tags = { "z-erp" })
    public Result<List<ErpPurchaseReturnDO>> list(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, required = false, description = "关键字", position = BizParam.Position.QUERY) String keyword,
            @RequestParam(required = false) @BizParam(name = "supplierId", type = BizField.FieldType.INTEGER, required = false, description = "供应商 ID", position = BizParam.Position.QUERY) Long supplierId,
            @RequestParam(required = false) @BizParam(name = "status", type = BizField.FieldType.STRING, required = false, description = "状态", position = BizParam.Position.QUERY) String status) {
        return Result.success(purchaseReturnService.list(keyword, supplierId, status));
    }

    @GetMapping("/get")
    @BizApi(summary = "采购退货单详情", description = "按 ID 查询采购退货单（含明细）", tags = { "z-erp" })
    public Result<ErpPurchaseReturnDetail> get(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "采购退货单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(purchaseReturnService.getById(id));
    }

    @PostMapping("/add")
    @BizApi(summary = "新建采购退货单", description = "新建采购退货单（DRAFT）", tags = { "z-erp" })
    public Result<ErpPurchaseReturnDetail> add(
            @RequestBody @BizParam(name = "request", type = BizField.FieldType.STRING, description = "采购退货单与明细", position = BizParam.Position.BODY) ErpPurchaseReturnCreateRequest request) {
        return Result.success(purchaseReturnService.create(request.getOrder(), request.getItems()));
    }

    @PostMapping("/return-out")
    @BizApi(summary = "采购退货出库", description = "DRAFT -> RETURNED，逐条明细扣减库存并写 OUT 流水", tags = { "z-erp" })
    public Result<ErpPurchaseReturnDetail> returnOut(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "采购退货单 ID", position = BizParam.Position.QUERY) Long id,
            @RequestParam(required = false) @BizParam(name = "operator", type = BizField.FieldType.STRING, required = false, description = "操作人", position = BizParam.Position.QUERY) String operator) {
        return Result.success(purchaseReturnService.returnOut(id, operator));
    }

    @PostMapping("/cancel")
    @BizApi(summary = "取消采购退货单", description = "仅 DRAFT 可取消", tags = { "z-erp" })
    public Result<ErpPurchaseReturnDO> cancel(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "采购退货单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(purchaseReturnService.cancel(id));
    }

    @PostMapping("/delete")
    @BizApi(summary = "删除采购退货单", description = "仅 DRAFT 可删除（连同明细）", tags = { "z-erp" })
    public Result<Boolean> delete(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "采购退货单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(purchaseReturnService.delete(id));
    }
}
