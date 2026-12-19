package com.zifang.z.erp.core.service;

import java.util.Map;

/**
 * ERP 总览统计服务.
 */
public interface ErpDashboardService {

    /** 总览统计：物料/供应商/仓库、库存量、低库存预警、采购/销售单状态汇总、近 5 条库存流水等. */
    Map<String, Object> stats();
}
