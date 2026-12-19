# z-erp 架构总览

## 1. 模块划分

| 模块 | 职责 | 关键类 |
|------|------|--------|
| `z-erp-core` | 领域模型、Mapper、业务服务 | `ErpMaterialDO` / `ErpSupplierDO` / `ErpWarehouseDO` / `ErpInventoryDO` / `ErpStockRecordDO` / `ErpPurchaseReturnDO` / `ErpPurchaseReturnItemDO` / `ErpSalesReturnDO` / `ErpSalesReturnItemDO` / `ErpStockTransferDO` / `ErpStockTransferItemDO` / `ErpStocktakeDO` / `ErpStocktakeItemDO` / `ErpPurchaseOrderDO` / `ErpPurchaseItemDO` / `ErpSalesOrderDO` / `ErpSalesItemDO` + 9 个 `*Mapper` + 7 个 `*ServiceImpl` + `ErpBusinessException` + `ErpOrderItemCommand` / `ErpPurchaseOrderDetail` / `ErpSalesOrderDetail` |
| `z-erp-web` | REST 接口、数据源装配、事务管理器、自动配置、异常透传 | `MaterialController` / `SupplierController` / `WarehouseController` / `InventoryController` / `PurchaseOrderController` / `SalesOrderController` / `DashboardController`；`ErpModuleDataSource`；`ErpTransactionManagerConfig`；`ErpAutoConfiguration`；`ErpExceptionAdvice`；`AutoConfiguration.imports` |
| `z-erp-admin` | 可执行管理端（fat jar 含前端静态资源） | `ZErpAdminApplication`；`ErpWebMvcConfig`（SPA 回落 `/z-erp/**`）；`application.yml`（8085） |
| `_frontend/z-erp-component` | 可复用 React 组件包 `@yuku123/z-erp-component` | `ERPApp`、`Dashboard`、`MaterialList`、`SupplierList`、`WarehouseList`、`InventoryList`、`PurchaseList`、`SalesList`、`ComponentDoc`、`services/api.ts` |
| `_frontend/z-erp-suit` | 独立运行壳 `@yuku123/z-erp-suit`（private） | `App`、`pages-manifest`、`LoginPage`、`HomePage` |

## 2. 装配方式

- 所有业务 bean（7 个 ServiceImpl、7 个 Controller、Advice、Config）通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 以 FQCN 显式注册，**刻意不用 `@ComponentScan`**（避免宿主双注册）。
- 数据源：`ErpModuleDataSource extends ModuleDataSourceTemplate`，`buildDataSource(env, "erp")` 读 `z.base.db.erp.*`（回落 `z.base.db.default.*`）；`@MapperScan(basePackages="com.zifang.z.erp.core.domain.mapper", sqlSessionFactoryRef="sqlSessionFactoryErp")`。
- 事务：`ErpTransactionManagerConfig` 提供 `transactionManagerErp`（经 `ModuleDataSourceTemplate.buildTransactionManager(dataSourceErp)` 构建，绑 `dataSourceErp`）；采购收货 / 销售发货 / 建单 / 删草稿标注 `@Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)`。
- `z-erp-admin` 的 `application.yml` 排除 `DataSourceAutoConfiguration`、`DataSourceTransactionManagerAutoConfiguration`、`DruidDataSourceAutoConfigure`、`MybatisPlusAutoConfiguration` 四项自动装配。
- 写路径不依赖数据库默认值：`createTime/updateTime` 在 Service 层手工赋值；ID 由 `@TableId(type=IdType.AUTO)` 回填。

## 3. 领域模型

- **物料 ErpMaterialDO** (`z_erp_material`)：code(唯一)、name、category、spec、unit、price(售价)、costPrice(成本价)、safetyStock(安全库存)、status(ENABLED/DISABLED)、remark。
- **供应商 ErpSupplierDO** (`z_erp_supplier`)：code(唯一)、name、contactName、phone、email、address、status、remark。
- **仓库 ErpWarehouseDO** (`z_erp_warehouse`)：code(唯一)、name、location、keeper、status、remark。
- **库存 ErpInventoryDO** (`z_erp_inventory`)：warehouseId、materialId、quantity；唯一维度 `(warehouse_id, material_id)`。
- **库存流水 ErpStockRecordDO** (`z_erp_stock_record`)：warehouseId、materialId、recordType(IN/OUT)、quantity、beforeQty、afterQty、refType(PURCHASE/SALE/ADJUST)、refId、remark、operator、createTime。
- **采购单 ErpPurchaseOrderDO** (`z_erp_purchase_order`)：orderNo、supplierId、warehouseId、status(DRAFT/RECEIVED/CANCELLED)、totalAmount、remark、owner、receivedTime。
- **采购明细 ErpPurchaseItemDO** (`z_erp_purchase_item`)：orderId、materialId、quantity、unitPrice、amount。
- **销售单 ErpSalesOrderDO** (`z_erp_sales_order`)：orderNo、customerName、warehouseId、status(DRAFT/SHIPPED/CANCELLED)、totalAmount、remark、owner、shippedTime。
- **销售明细 ErpSalesItemDO** (`z_erp_sales_item`)：orderId、materialId、quantity、unitPrice、amount。

## 4. 业务校验与事务

- **物料/供应商/仓库**：编码与名称必填；编码全局唯一；缺省 `status=ENABLED`。仓库有库存记录时删除抛 `ErpBusinessException`。
- **库存出入库**：数量必须 > 0；仓库与物料必须存在；出库先读当前库存（无记录视为 0），库存不足抛异常（"库存不足：物料[...] 当前库存 x，本次需要 y"）；每次变动写一条流水（`beforeQty → afterQty`）。
- **采购下单**：供应商/仓库/明细必填且存在；每行物料存在、数量 > 0、单价 >= 0（缺省取物料成本价）；`amount = qty * unitPrice` 保留 2 位，`totalAmount` 为明细之和；单号缺省 `PO + yyyyMMddHHmmssSSS + 2 位随机`；状态 DRAFT。
- **采购收货**：仅 DRAFT 可收货；逐条调用 `inventoryService.stockIn(..., "PURCHASE", orderId, ...)`；置 RECEIVED + receivedTime；整体在 `transactionManagerErp` 事务中。
- **销售下单**：客户名称/仓库/明细必填且存在；单价缺省取物料售价；单号缺省 `SO...`；状态 DRAFT。
- **销售发货**：仅 DRAFT 可发货；逐条调用 `inventoryService.stockOut(..., "SALE", orderId, ...)`；任一明细库存不足抛异常 → 事务回滚（已扣减的前序明细也回滚），单据保持 DRAFT；全部成功后置 SHIPPED + shippedTime。
- **取消/删除**：仅 DRAFT 可取消（→ CANCELLED）或删除（连明细）；非草稿抛业务异常。
- 业务异常经 `ErpExceptionAdvice`（`@Order(HIGHEST_PRECEDENCE)`）转为 `Result.fail(msg).code(code)`，HTTP 200 + 信封 `success=false`。

## 5. 前端

- `ERPApp` 按 `pathname` 推导挂载前缀（正则 `/(?:z-)?erp(?=\/|$)`），切相对段 `switch` 分发；进模块先探 `dashboardApi.stats()`，后端不可达时给出提示（`/docs` 除外）。
- 接口层走 `createRequest`（@yuku123/z-frontend-common）：自动解包 `{code,data,message}`、附带 `Authorization: Bearer`。
- 构建：`z-erp-admin` 的 `frontend-maven-plugin` 安装 node v22.14.0 → `npm run build`（先构组件包再构 suit）→ `maven-resources-plugin` 把 `dist/` 复制进 `target/classes/static/` → `spring-boot-maven-plugin repackage`。
