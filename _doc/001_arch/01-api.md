# z-erp API 一览

所有接口统一返回 `Result` 信封：`{ "code": 200, "success": true, "message": null, "data": ... }`；业务错误返回 HTTP 200 + `success=false`、`code=400`（或 404）。

## 物料 `/api/erp/material`

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| GET | `/list` | query: keyword, category, status（均可选） | `ErpMaterialDO[]` |
| GET | `/get` | query: id | `ErpMaterialDO` |
| POST | `/add` | body: `ErpMaterialDO` | `ErpMaterialDO`（含回填 id） |
| POST | `/update` | query: id; body: 待更新字段 | `ErpMaterialDO` |
| POST | `/delete` | query: id | `Boolean` |

## 供应商 `/api/erp/supplier`

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| GET | `/list` | query: keyword, status（可选） | `ErpSupplierDO[]` |
| GET | `/get` | query: id | `ErpSupplierDO` |
| POST | `/add` | body: `ErpSupplierDO` | `ErpSupplierDO` |
| POST | `/update` | query: id; body: 待更新字段 | `ErpSupplierDO` |
| POST | `/delete` | query: id | `Boolean` |

## 仓库 `/api/erp/warehouse`

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| GET | `/list` | query: keyword, status（可选） | `ErpWarehouseDO[]` |
| GET | `/get` | query: id | `ErpWarehouseDO` |
| POST | `/add` | body: `ErpWarehouseDO` | `ErpWarehouseDO` |
| POST | `/update` | query: id; body: 待更新字段 | `ErpWarehouseDO` |
| POST | `/delete` | query: id | `Boolean`（有库存记录时失败） |

## 库存 `/api/erp/inventory`

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| GET | `/list` | query: warehouseId, materialId, keyword（可选） | `ErpInventoryDO[]` |
| GET | `/get` | query: warehouseId, materialId | `ErpInventoryDO`（可空） |
| POST | `/stock-in` | body: `{warehouseId, materialId, quantity, refType?, refId?, remark?, operator?}` | `ErpInventoryDO`（入库后库存） |
| POST | `/stock-out` | body 同上 | `ErpInventoryDO`（库存不足 → success=false, code=400） |
| GET | `/records` | query: warehouseId, materialId, recordType(IN|OUT)（可选） | `ErpStockRecordDO[]` |

## 采购单 `/api/erp/purchase`

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| GET | `/list` | query: keyword, supplierId, status（可选） | `ErpPurchaseOrderDO[]` |
| GET | `/get` | query: id | `ErpPurchaseOrderDetail` `{order, items[]}` |
| POST | `/add` | body: `{order: ErpPurchaseOrderDO, items: [{materialId, quantity, unitPrice?}]}` | `ErpPurchaseOrderDetail` |
| POST | `/receive` | query: id, operator? | `ErpPurchaseOrderDetail`（仅 DRAFT；写库存 + IN 流水） |
| POST | `/cancel` | query: id | `ErpPurchaseOrderDO`（仅 DRAFT） |
| POST | `/delete` | query: id | `Boolean`（仅 DRAFT，连明细） |

## 销售单 `/api/erp/sales`

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| GET | `/list` | query: keyword, customerName, status（可选） | `ErpSalesOrderDO[]` |
| GET | `/get` | query: id | `ErpSalesOrderDetail` `{order, items[]}` |
| POST | `/add` | body: `{order: ErpSalesOrderDO, items: [{materialId, quantity, unitPrice?}]}` | `ErpSalesOrderDetail` |
| POST | `/ship` | query: id, operator? | `ErpSalesOrderDetail`（仅 DRAFT；校验库存并扣减 + OUT 流水，不足整体回滚） |
| POST | `/cancel` | query: id | `ErpSalesOrderDO`（仅 DRAFT） |
| POST | `/delete` | query: id | `Boolean`（仅 DRAFT，连明细） |

## 总览 `/api/erp/dashboard`

| 方法 | 路径 | 返回 |
|------|------|------|
| GET | `/stats` | `{ totalMaterials, totalSuppliers, totalWarehouses, totalInventoryRecords, totalInventoryQuantity, lowStockCount, lowStockMaterials[{materialId, code, name, unit, safetyStock, currentQuantity}], totalPurchaseOrders, purchaseByStatus:{DRAFT/RECEIVED/CANCELLED:{count, amount}}, totalPurchaseAmount, totalSalesOrders, salesByStatus:{DRAFT/SHIPPED/CANCELLED:{count, amount}}, totalSalesAmount, totalStockInQuantity, totalStockOutQuantity, recentRecords[] }` |
