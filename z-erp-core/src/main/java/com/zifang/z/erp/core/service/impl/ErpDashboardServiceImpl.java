package com.zifang.z.erp.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.z.erp.core.domain.entity.ErpInventoryDO;
import com.zifang.z.erp.core.domain.entity.ErpMaterialDO;
import com.zifang.z.erp.core.domain.entity.ErpPurchaseOrderDO;
import com.zifang.z.erp.core.domain.entity.ErpPurchaseReturnDO;
import com.zifang.z.erp.core.domain.entity.ErpSalesOrderDO;
import com.zifang.z.erp.core.domain.entity.ErpSalesReturnDO;
import com.zifang.z.erp.core.domain.entity.ErpStocktakeDO;
import com.zifang.z.erp.core.domain.entity.ErpStockTransferDO;
import com.zifang.z.erp.core.domain.entity.ErpStockRecordDO;
import com.zifang.z.erp.core.domain.entity.ErpSupplierDO;
import com.zifang.z.erp.core.domain.entity.ErpWarehouseDO;
import com.zifang.z.erp.core.domain.mapper.ErpInventoryMapper;
import com.zifang.z.erp.core.domain.mapper.ErpMaterialMapper;
import com.zifang.z.erp.core.domain.mapper.ErpPurchaseOrderMapper;
import com.zifang.z.erp.core.domain.mapper.ErpPurchaseReturnMapper;
import com.zifang.z.erp.core.domain.mapper.ErpSalesOrderMapper;
import com.zifang.z.erp.core.domain.mapper.ErpSalesReturnMapper;
import com.zifang.z.erp.core.domain.mapper.ErpStockRecordMapper;
import com.zifang.z.erp.core.domain.mapper.ErpStockTransferMapper;
import com.zifang.z.erp.core.domain.mapper.ErpStocktakeMapper;
import com.zifang.z.erp.core.domain.mapper.ErpSupplierMapper;
import com.zifang.z.erp.core.domain.mapper.ErpWarehouseMapper;
import com.zifang.z.erp.core.service.ErpDashboardService;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ERP 总览统计实现.
 */
@Service
public class ErpDashboardServiceImpl implements ErpDashboardService {

    @Resource
    private ErpMaterialMapper materialMapper;
    @Resource
    private ErpSupplierMapper supplierMapper;
    @Resource
    private ErpWarehouseMapper warehouseMapper;
    @Resource
    private ErpInventoryMapper inventoryMapper;
    @Resource
    private ErpStockRecordMapper stockRecordMapper;
    @Resource
    private ErpPurchaseOrderMapper purchaseOrderMapper;
    @Resource
    private ErpSalesOrderMapper salesOrderMapper;
    @Resource
    private ErpPurchaseReturnMapper purchaseReturnMapper;
    @Resource
    private ErpSalesReturnMapper salesReturnMapper;
    @Resource
    private ErpStockTransferMapper stockTransferMapper;
    @Resource
    private ErpStocktakeMapper stocktakeMapper;

    @Override
    public Map<String, Object> stats() {
        Map<String, Object> stats = new LinkedHashMap<>();

        List<ErpMaterialDO> materials = materialMapper.selectList(new QueryWrapper<>());
        List<ErpSupplierDO> suppliers = supplierMapper.selectList(new QueryWrapper<>());
        List<ErpWarehouseDO> warehouses = warehouseMapper.selectList(new QueryWrapper<>());
        List<ErpInventoryDO> inventories = inventoryMapper.selectList(new QueryWrapper<>());

        stats.put("totalMaterials", materials.size());
        stats.put("totalSuppliers", suppliers.size());
        stats.put("totalWarehouses", warehouses.size());
        stats.put("totalInventoryRecords", inventories.size());

        BigDecimal totalQty = BigDecimal.ZERO;
        Map<Long, BigDecimal> qtyByMaterial = new HashMap<>();
        for (ErpInventoryDO inv : inventories) {
            BigDecimal q = inv.getQuantity() == null ? BigDecimal.ZERO : inv.getQuantity();
            totalQty = totalQty.add(q);
            qtyByMaterial.merge(inv.getMaterialId(), q, BigDecimal::add);
        }
        stats.put("totalInventoryQuantity", totalQty);

        // 低库存预警：物料库存总量 < 安全库存
        List<Map<String, Object>> lowStockMaterials = new ArrayList<>();
        for (ErpMaterialDO m : materials) {
            BigDecimal safety = m.getSafetyStock() == null ? BigDecimal.ZERO : m.getSafetyStock();
            BigDecimal current = qtyByMaterial.getOrDefault(m.getId(), BigDecimal.ZERO);
            if (safety.compareTo(BigDecimal.ZERO) > 0 && current.compareTo(safety) < 0) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("materialId", m.getId());
                row.put("code", m.getCode());
                row.put("name", m.getName());
                row.put("unit", m.getUnit());
                row.put("safetyStock", safety);
                row.put("currentQuantity", current);
                lowStockMaterials.add(row);
            }
        }
        stats.put("lowStockCount", lowStockMaterials.size());
        stats.put("lowStockMaterials", lowStockMaterials);

        // 采购单按状态
        List<ErpPurchaseOrderDO> purchaseOrders = purchaseOrderMapper.selectList(new QueryWrapper<>());
        Map<String, Object> purchaseByStatus = initStatusMap(
                ErpPurchaseOrderDO.STATUS_DRAFT, ErpPurchaseOrderDO.STATUS_RECEIVED, ErpPurchaseOrderDO.STATUS_CANCELLED);
        BigDecimal purchaseAmount = BigDecimal.ZERO;
        for (ErpPurchaseOrderDO o : purchaseOrders) {
            Map<String, Object> bucket = (Map<String, Object>) purchaseByStatus.get(o.getStatus());
            if (bucket != null) {
                bucket.put("count", ((Integer) bucket.get("count")) + 1);
                bucket.put("amount", ((BigDecimal) bucket.get("amount")).add(nvl(o.getTotalAmount())));
            }
            if (!ErpPurchaseOrderDO.STATUS_CANCELLED.equals(o.getStatus())) {
                purchaseAmount = purchaseAmount.add(nvl(o.getTotalAmount()));
            }
        }
        stats.put("totalPurchaseOrders", purchaseOrders.size());
        stats.put("purchaseByStatus", purchaseByStatus);
        stats.put("totalPurchaseAmount", purchaseAmount);

        // 销售单按状态
        List<ErpSalesOrderDO> salesOrders = salesOrderMapper.selectList(new QueryWrapper<>());
        Map<String, Object> salesByStatus = initStatusMap(
                ErpSalesOrderDO.STATUS_DRAFT, ErpSalesOrderDO.STATUS_SHIPPED, ErpSalesOrderDO.STATUS_CANCELLED);
        BigDecimal salesAmount = BigDecimal.ZERO;
        for (ErpSalesOrderDO o : salesOrders) {
            Map<String, Object> bucket = (Map<String, Object>) salesByStatus.get(o.getStatus());
            if (bucket != null) {
                bucket.put("count", ((Integer) bucket.get("count")) + 1);
                bucket.put("amount", ((BigDecimal) bucket.get("amount")).add(nvl(o.getTotalAmount())));
            }
            if (!ErpSalesOrderDO.STATUS_CANCELLED.equals(o.getStatus())) {
                salesAmount = salesAmount.add(nvl(o.getTotalAmount()));
            }
        }
        stats.put("totalSalesOrders", salesOrders.size());
        stats.put("salesByStatus", salesByStatus);
        stats.put("totalSalesAmount", salesAmount);

        // 采购退货：按状态 + 非取消总额
        List<ErpPurchaseReturnDO> purchaseReturns = purchaseReturnMapper.selectList(new QueryWrapper<>());
        Map<String, Object> purchaseReturnByStatus = initStatusMap(
                ErpPurchaseReturnDO.STATUS_DRAFT, ErpPurchaseReturnDO.STATUS_RETURNED, ErpPurchaseReturnDO.STATUS_CANCELLED);
        BigDecimal purchaseReturnAmount = BigDecimal.ZERO;
        for (ErpPurchaseReturnDO r : purchaseReturns) {
            Map<String, Object> bucket = (Map<String, Object>) purchaseReturnByStatus.get(r.getStatus());
            if (bucket != null) {
                bucket.put("count", ((Integer) bucket.get("count")) + 1);
                bucket.put("amount", ((BigDecimal) bucket.get("amount")).add(nvl(r.getTotalAmount())));
            }
            if (!ErpPurchaseReturnDO.STATUS_CANCELLED.equals(r.getStatus())) {
                purchaseReturnAmount = purchaseReturnAmount.add(nvl(r.getTotalAmount()));
            }
        }
        stats.put("totalPurchaseReturns", purchaseReturns.size());
        stats.put("purchaseReturnByStatus", purchaseReturnByStatus);
        stats.put("totalPurchaseReturnAmount", purchaseReturnAmount);

        // 销售退货：按状态 + 非取消总额
        List<ErpSalesReturnDO> salesReturns = salesReturnMapper.selectList(new QueryWrapper<>());
        Map<String, Object> salesReturnByStatus = initStatusMap(
                ErpSalesReturnDO.STATUS_DRAFT, ErpSalesReturnDO.STATUS_RETURNED, ErpSalesReturnDO.STATUS_CANCELLED);
        BigDecimal salesReturnAmount = BigDecimal.ZERO;
        for (ErpSalesReturnDO r : salesReturns) {
            Map<String, Object> bucket = (Map<String, Object>) salesReturnByStatus.get(r.getStatus());
            if (bucket != null) {
                bucket.put("count", ((Integer) bucket.get("count")) + 1);
                bucket.put("amount", ((BigDecimal) bucket.get("amount")).add(nvl(r.getTotalAmount())));
            }
            if (!ErpSalesReturnDO.STATUS_CANCELLED.equals(r.getStatus())) {
                salesReturnAmount = salesReturnAmount.add(nvl(r.getTotalAmount()));
            }
        }
        stats.put("totalSalesReturns", salesReturns.size());
        stats.put("salesReturnByStatus", salesReturnByStatus);
        stats.put("totalSalesReturnAmount", salesReturnAmount);

        // 库存调拨 / 库存盘点：按状态计数
        List<ErpStockTransferDO> transfers = stockTransferMapper.selectList(new QueryWrapper<>());
        Map<String, Object> transferByStatus = initStatusMap(
                ErpStockTransferDO.STATUS_DRAFT, ErpStockTransferDO.STATUS_DONE, ErpStockTransferDO.STATUS_CANCELLED);
        for (ErpStockTransferDO t : transfers) {
            Map<String, Object> bucket = (Map<String, Object>) transferByStatus.get(t.getStatus());
            if (bucket != null) {
                bucket.put("count", ((Integer) bucket.get("count")) + 1);
            }
        }
        stats.put("totalStockTransfers", transfers.size());
        stats.put("transferByStatus", transferByStatus);

        List<ErpStocktakeDO> stocktakes = stocktakeMapper.selectList(new QueryWrapper<>());
        Map<String, Object> stocktakeByStatus = initStatusMap(
                ErpStocktakeDO.STATUS_DRAFT, ErpStocktakeDO.STATUS_DONE, ErpStocktakeDO.STATUS_CANCELLED);
        for (ErpStocktakeDO s0 : stocktakes) {
            Map<String, Object> bucket = (Map<String, Object>) stocktakeByStatus.get(s0.getStatus());
            if (bucket != null) {
                bucket.put("count", ((Integer) bucket.get("count")) + 1);
            }
        }
        stats.put("totalStocktakes", stocktakes.size());
        stats.put("stocktakeByStatus", stocktakeByStatus);

        // 出入库流水总量
        List<ErpStockRecordDO> records = stockRecordMapper.selectList(new QueryWrapper<>());
        BigDecimal stockInQty = BigDecimal.ZERO;
        BigDecimal stockOutQty = BigDecimal.ZERO;
        for (ErpStockRecordDO r : records) {
            if ("IN".equals(r.getRecordType())) {
                stockInQty = stockInQty.add(nvl(r.getQuantity()));
            } else if ("OUT".equals(r.getRecordType())) {
                stockOutQty = stockOutQty.add(nvl(r.getQuantity()));
            }
        }
        stats.put("totalStockInQuantity", stockInQty);
        stats.put("totalStockOutQuantity", stockOutQty);

        List<ErpStockRecordDO> recent = stockRecordMapper.selectList(
                new QueryWrapper<ErpStockRecordDO>().orderByDesc("id").last("LIMIT 5"));
        stats.put("recentRecords", recent);

        return stats;
    }

    private Map<String, Object> initStatusMap(String... statuses) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (String s : statuses) {
            Map<String, Object> bucket = new LinkedHashMap<>();
            bucket.put("count", 0);
            bucket.put("amount", BigDecimal.ZERO);
            map.put(s, bucket);
        }
        return map;
    }

    private static BigDecimal nvl(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
