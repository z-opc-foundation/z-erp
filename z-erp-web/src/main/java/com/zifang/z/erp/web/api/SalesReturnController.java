package com.zifang.z.erp.web.api;

import com.zifang.util.core.meta.Result;
import com.zifang.z.erp.core.domain.entity.ErpSalesReturnDO;
import com.zifang.z.erp.core.service.ErpSalesReturnDetail;
import com.zifang.z.erp.core.service.ErpSalesReturnService;
import com.zifang.z.erp.web.api.dto.ErpSalesReturnCreateRequest;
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
 * ERP 销售退货 API：退货入库增加库存.
 */
@RestController("erpSalesReturnController")
@RequestMapping("/api/erp/sales-return")
public class SalesReturnController {

    @Resource
    private ErpSalesReturnService salesReturnService;

    @GetMapping("/list")
    @BizApi(summary = "销售退货单列表", description = "按关键字/客户/状态筛选销售退货单", tags = { "z-erp" })
    public Result<List<ErpSalesReturnDO>> list(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, required = false, description = "关键字", position = BizParam.Position.QUERY) String keyword,
            @RequestParam(required = false) @BizParam(name = "customerName", type = BizField.FieldType.STRING, required = false, description = "客户名称", position = BizParam.Position.QUERY) String customerName,
            @RequestParam(required = false) @BizParam(name = "status", type = BizField.FieldType.STRING, required = false, description = "状态", position = BizParam.Position.QUERY) String status) {
        return Result.success(salesReturnService.list(keyword, customerName, status));
    }

    @GetMapping("/get")
    @BizApi(summary = "销售退货单详情", description = "按 ID 查询销售退货单（含明细）", tags = { "z-erp" })
    public Result<ErpSalesReturnDetail> get(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "销售退货单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(salesReturnService.getById(id));
    }

    @PostMapping("/add")
    @BizApi(summary = "新建销售退货单", description = "新建销售退货单（DRAFT）", tags = { "z-erp" })
    public Result<ErpSalesReturnDetail> add(
            @RequestBody @BizParam(name = "request", type = BizField.FieldType.STRING, description = "销售退货单与明细", position = BizParam.Position.BODY) ErpSalesReturnCreateRequest request) {
        return Result.success(salesReturnService.create(request.getOrder(), request.getItems()));
    }

    @PostMapping("/return-in")
    @BizApi(summary = "销售退货入库", description = "DRAFT -> RETURNED，逐条明细写入库存与 IN 流水", tags = { "z-erp" })
    public Result<ErpSalesReturnDetail> returnIn(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "销售退货单 ID", position = BizParam.Position.QUERY) Long id,
            @RequestParam(required = false) @BizParam(name = "operator", type = BizField.FieldType.STRING, required = false, description = "操作人", position = BizParam.Position.QUERY) String operator) {
        return Result.success(salesReturnService.returnIn(id, operator));
    }

    @PostMapping("/cancel")
    @BizApi(summary = "取消销售退货单", description = "仅 DRAFT 可取消", tags = { "z-erp" })
    public Result<ErpSalesReturnDO> cancel(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "销售退货单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(salesReturnService.cancel(id));
    }

    @PostMapping("/delete")
    @BizApi(summary = "删除销售退货单", description = "仅 DRAFT 可删除（连同明细）", tags = { "z-erp" })
    public Result<Boolean> delete(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "销售退货单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(salesReturnService.delete(id));
    }
}
