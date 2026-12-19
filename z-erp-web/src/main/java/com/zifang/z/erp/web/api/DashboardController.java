package com.zifang.z.erp.web.api;

import com.zifang.util.core.meta.Result;
import com.zifang.z.erp.core.service.ErpDashboardService;
import com.zifang.z.meta.api.annotation.BizApi;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * ERP 总览 API.
 */
@RestController("erpDashboardController")
@RequestMapping("/api/erp/dashboard")
public class DashboardController {

    @Resource
    private ErpDashboardService dashboardService;

    @GetMapping("/stats")
    @BizApi(summary = "总览统计", description = "物料/供应商/仓库/库存/采购/销售总览统计", tags = { "z-erp" })
    public Result<Map<String, Object>> stats() {
        return Result.success(dashboardService.stats());
    }
}
