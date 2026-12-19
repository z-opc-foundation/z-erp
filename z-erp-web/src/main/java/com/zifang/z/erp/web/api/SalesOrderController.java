package com.zifang.z.erp.web.api;

import com.zifang.util.core.meta.Result;
import com.zifang.z.erp.core.domain.entity.ErpSalesOrderDO;
import com.zifang.z.erp.core.service.ErpSalesOrderDetail;
import com.zifang.z.erp.core.service.ErpSalesOrderService;
import com.zifang.z.erp.web.api.dto.ErpSalesOrderCreateRequest;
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
 * ERP 销售单 API.
 */
@RestController("erpSalesOrderController")
@RequestMapping("/api/erp/sales")
public class SalesOrderController {

    @Resource
    private ErpSalesOrderService salesOrderService;

    @GetMapping("/list")
    @BizApi(summary = "销售单列表", description = "按关键字/客户/状态筛选销售单", tags = { "z-erp" })
    public Result<List<ErpSalesOrderDO>> list(
            @RequestParam(required = false) @BizParam(name = "keyword", type = BizField.FieldType.STRING, required = false, description = "关键字", position = BizParam.Position.QUERY) String keyword,
            @RequestParam(required = false) @BizParam(name = "customerName", type = BizField.FieldType.STRING, required = false, description = "客户名称", position = BizParam.Position.QUERY) String customerName,
            @RequestParam(required = false) @BizParam(name = "status", type = BizField.FieldType.STRING, required = false, description = "状态", position = BizParam.Position.QUERY) String status) {
        return Result.success(salesOrderService.list(keyword, customerName, status));
    }

    @GetMapping("/get")
    @BizApi(summary = "销售单详情", description = "按 ID 查询销售单（含明细）", tags = { "z-erp" })
    public Result<ErpSalesOrderDetail> get(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "销售单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(salesOrderService.getById(id));
    }

    @PostMapping("/add")
    @BizApi(summary = "新建销售单", description = "新建销售单（DRAFT）", tags = { "z-erp" })
    public Result<ErpSalesOrderDetail> add(
            @RequestBody @BizParam(name = "request", type = BizField.FieldType.STRING, description = "销售单与明细", position = BizParam.Position.BODY) ErpSalesOrderCreateRequest request) {
        return Result.success(salesOrderService.create(request.getOrder(), request.getItems()));
    }

    @PostMapping("/ship")
    @BizApi(summary = "销售发货出库", description = "DRAFT -> SHIPPED，校验库存充足后逐条扣减并写 OUT 流水", tags = { "z-erp" })
    public Result<ErpSalesOrderDetail> ship(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "销售单 ID", position = BizParam.Position.QUERY) Long id,
            @RequestParam(required = false) @BizParam(name = "operator", type = BizField.FieldType.STRING, required = false, description = "操作人", position = BizParam.Position.QUERY) String operator) {
        return Result.success(salesOrderService.ship(id, operator));
    }

    @PostMapping("/cancel")
    @BizApi(summary = "取消销售单", description = "仅 DRAFT 可取消", tags = { "z-erp" })
    public Result<ErpSalesOrderDO> cancel(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "销售单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(salesOrderService.cancel(id));
    }

    @PostMapping("/delete")
    @BizApi(summary = "删除销售单", description = "仅 DRAFT 可删除（连同明细）", tags = { "z-erp" })
    public Result<Boolean> delete(
            @RequestParam @BizParam(name = "id", type = BizField.FieldType.INTEGER, description = "销售单 ID", position = BizParam.Position.QUERY) Long id) {
        return Result.success(salesOrderService.delete(id));
    }
}
