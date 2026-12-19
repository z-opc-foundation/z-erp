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


## 采购退货 `/api/erp/purchase-return`

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| GET | `/list` | query: keyword, supplierId, status（可选） | `ErpPurchaseReturnDO[]` |
| GET | `/get` | query: id | `{order, items}` |
| POST | `/add` | body: `{order: {...}, items: [{materialId, quantity, unitPrice}]}` | `{order, items}`（DRAFT，状态 DRAFT→RETURNED） |
| POST | `/return-out` | query: id, operator（可选） | `{order, items}`（扣库存写 OUT 流水 `PURCHASE_RETURN`） |
| POST | `/cancel` / `/delete` | query: id | 仅 DRAFT |

## 销售退货 `/api/erp/sales-return`

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| GET | `/list` | query: keyword, customerName, status（可选） | `ErpSalesReturnDO[]` |
| GET | `/get` | query: id | `{order, items}` |
| POST | `/add` | body: `{order: {...}, items: [{materialId, quantity, unitPrice}]}` | `{order, items}`（DRAFT） |
| POST | `/return-in` | query: id, operator（可选） | `{order, items}`（加库存写 IN 流水 `SALE_RETURN`） |
| POST | `/cancel` / `/delete` | query: id | 仅 DRAFT |

## 库存调拨 `/api/erp/stock-transfer`

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| GET | `/list` | query: keyword, fromWarehouseId, toWarehouseId, status（可选） | `ErpStockTransferDO[]` |
| GET | `/get` | query: id | `{transfer, items}` |
| POST | `/add` | body: `{transfer: {fromWarehouseId, toWarehouseId, ...}, items: [{materialId, quantity}]}` | `{transfer, items}`（DRAFT） |
| POST | `/complete` | query: id, operator（可选） | `{transfer, items}`（源仓 OUT + 目标仓 IN，`TRANSFER` 流水） |
| POST | `/cancel` / `/delete` | query: id | 仅 DRAFT |

## 库存盘点 `/api/erp/stocktake`

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| GET | `/list` | query: keyword, warehouseId, status（可选） | `ErpStocktakeDO[]` |
| GET | `/get` | query: id | `{stocktake, items}` |
| POST | `/add` | body: `{stocktake: {warehouseId, ...}, items?: [{materialId, actualQty}]}` | `{stocktake, items}`（DRAFT，按库存生成 bookQty） |
| POST | `/update-items` | query: id; body: `{items: [{materialId, actualQty}]}` | `{stocktake, items}`（刷新 diffQty） |
| POST | `/complete` | query: id, operator（可选） | `{stocktake, items}`（盘盈 IN / 盘亏 OUT，`STOCKTAKE` 流水） |
| POST | `/cancel` / `/delete` | query: id | 仅 DRAFT |

## 总览扩展字段

`/api/erp/dashboard/stats` 在原有字段上追加：`totalPurchaseReturns, purchaseReturnByStatus, totalPurchaseReturnAmount, totalSalesReturns, salesReturnByStatus, totalSalesReturnAmount, totalStockTransfers, transferByStatus, totalStocktakes, stocktakeByStatus`。
