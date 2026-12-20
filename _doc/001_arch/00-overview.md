# z-erp 架构总览

## 1. 模块划分

| 模块 | 职责 | 关键类 |
|------|------|--------|
| `z-erp-core` | 领域模型、Mapper、业务服务 | 17 个 `Erp*DO`（Material / Supplier / Warehouse / Inventory / StockRecord / PurchaseOrder + PurchaseItem / SalesOrder + SalesItem / PurchaseReturn + PurchaseReturnItem / SalesReturn + SalesReturnItem / StockTransfer + StockTransferItem / Stocktake + StocktakeItem）+ 17 个 `*Mapper` + 11 个 Service 接口/实现（Material / Supplier / Warehouse / Inventory / PurchaseOrder / SalesOrder / PurchaseReturn / SalesReturn / StockTransfer / Stocktake / Dashboard）+ `ErpBusinessException` + `ErpOrderItemCommand` / `ErpPurchaseOrderDetail` / `ErpSalesOrderDetail` 等 |
| `z-erp-web` | REST 接口、数据源装配、事务管理器、自动配置、异常透传 | `MaterialController` / `SupplierController` / `WarehouseController` / `InventoryController` / `PurchaseOrderController` / `SalesOrderController` / `PurchaseReturnController` / `SalesReturnController` / `StockTransferController` / `StocktakeController` / `DashboardController`（11 个）；`ErpModuleDataSource`；`ErpTransactionManagerConfig`；`ErpAutoConfiguration`；`ErpExceptionAdvice`；`AutoConfiguration.imports` |
| `z-erp-admin` | 可执行管理端（fat jar 含前端静态资源） | `ZErpAdminApplication`；`ErpWebMvcConfig`（SPA 回落 `/z-erp/**`）；`application.yml`（8085） |
| `_frontend/z-erp-component` | 可复用 React 组件包 `@yuku123/z-erp-component` | `ERPApp`、`Dashboard`、`MaterialList`、`SupplierList`、`WarehouseList`、`InventoryList`、`PurchaseList`、`SalesList`、`PurchaseReturnList`、`SalesReturnList`、`StockTransferList`、`StocktakeList`、`ComponentDoc`、`spec.tsx`、`services/api.ts` |
| `_frontend/z-erp-suit` | 独立运行壳 `@yuku123/z-erp-suit`（private） | `App`、`pages-manifest`（共享 `LoginPage`）、`HomePage`、`public/icon.png` |

## 2. 装配方式

- 所有业务 bean（11 个 Service 实现、11 个 Controller、Advice、Config）通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 以 FQCN 显式注册，**刻意不用 `@ComponentScan`**（避免宿主双注册）。
- 数据源：`ErpModuleDataSource extends ModuleDataSourceTemplate`，`buildDataSource(env, "erp")` 读 `z.base.db.erp.*`（回落 `z.base.db.default.*`）；支持 `jdbc-url`/`url` + `driver-class-name` 直配（H2 测试/非 MySQL 库）与方言 URL 拼装；`@MapperScan(basePackages="com.zifang.z.erp.core.domain.mapper", sqlSessionFactoryRef="sqlSessionFactoryErp")`，`buildSqlSessionFactory` 传入本域 `com.zifang.z.erp.core.domain.entity` 作为 typeAliasesPackage。
- 事务：`ErpTransactionManagerConfig` 提供 `transactionManagerErp`（经 `ModuleDataSourceTemplate.buildTransactionManager(dataSourceErp)` 构建，绑 `dataSourceErp`）；所有多写操作（采购/销售/采退/销退的建单、收货/发货/退货、取消、删单；调拨建单/完成/取消/删除；盘点建单/更新实盘/完成/取消/删除）均标注 `@Transactional(transactionManager = "transactionManagerErp", rollbackFor = Exception.class)`。
- `z-erp-admin` 的 `application.yml` 排除 `DataSourceAutoConfiguration`、`DataSourceTransactionManagerAutoConfiguration`、`DruidDataSourceAutoConfigure`、`MybatisPlusAutoConfiguration` 四项自动装配。
- 写路径不依赖数据库默认值：`createTime/updateTime` 在 Service 层手工赋值；ID 由 `@TableId(type=IdType.AUTO)` 回填。

## 3. 领域模型

- **物料 ErpMaterialDO** (`z_erp_material`)：code(唯一)、name、category、spec、unit、price(售价)、costPrice(成本价)、safetyStock(安全库存)、status(ENABLED/DISABLED)、remark。
- **供应商 ErpSupplierDO** (`z_erp_supplier`)：code(唯一)、name、contactName、phone、email、address、status、remark。
- **仓库 ErpWarehouseDO** (`z_erp_warehouse`)：code(唯一)、name、location、keeper、status、remark。
- **库存 ErpInventoryDO** (`z_erp_inventory`)：warehouseId、materialId、quantity；唯一维度 `(warehouse_id, material_id)`。
- **库存流水 ErpStockRecordDO** (`z_erp_stock_record`)：warehouseId、materialId、recordType(IN/OUT)、quantity、beforeQty、afterQty、refType(PURCHASE/SALE/ADJUST/PURCHASE_RETURN/SALE_RETURN/TRANSFER/STOCKTAKE)、refId、remark、operator、createTime。
- **采购单 ErpPurchaseOrderDO** (`z_erp_purchase_order`)：orderNo、supplierId、warehouseId、status(DRAFT/RECEIVED/CANCELLED)、totalAmount、remark、owner、receivedTime。
- **采购明细 ErpPurchaseItemDO** (`z_erp_purchase_item`)：orderId、materialId、quantity、unitPrice、amount。
- **销售单 ErpSalesOrderDO** (`z_erp_sales_order`)：orderNo、customerName、warehouseId、status(DRAFT/SHIPPED/CANCELLED)、totalAmount、remark、owner、shippedTime。
- **销售明细 ErpSalesItemDO** (`z_erp_sales_item`)：orderId、materialId、quantity、unitPrice、amount。
- **采购退货单 ErpPurchaseReturnDO / ErpPurchaseReturnItemDO**：returnNo、supplierId、warehouseId、status(DRAFT/RETURNED/CANCELLED)、totalAmount、remark、owner、returnedTime + 明细（materialId、quantity、unitPrice、amount）。
- **销售退货单 ErpSalesReturnDO / ErpSalesReturnItemDO**：returnNo、customerName、warehouseId、status(DRAFT/RETURNED/CANCELLED)、totalAmount、remark、owner、returnedTime + 明细。
- **库存调拨单 ErpStockTransferDO / ErpStockTransferItemDO**：transferNo、fromWarehouseId、toWarehouseId、status(DRAFT/DONE/CANCELLED)、remark、owner、transferredTime + 明细（materialId、quantity）。
- **库存盘点单 ErpStocktakeDO / ErpStocktakeItemDO**：stocktakeNo、warehouseId、status(DRAFT/DONE/CANCELLED)、remark、owner、doneTime + 明细（materialId、bookQty、actualQty、diffQty）。

## 4. 业务校验与事务

- **物料/供应商/仓库**：编码与名称必填；编码全局唯一；缺省 `status=ENABLED`。仓库有库存记录时删除抛 `ErpBusinessException`。
- **库存出入库**：数量必须 > 0；仓库与物料必须存在；出库先读当前库存（无记录视为 0），库存不足抛异常（"库存不足：物料[...] 当前库存 x，本次需要 y"）；每次变动写一条流水（`beforeQty → afterQty`）。
- **采购下单**：供应商/仓库/明细必填且存在；每行物料存在、数量 > 0、单价 >= 0（缺省取物料成本价）；`amount = qty * unitPrice` 保留 2 位，`totalAmount` 为明细之和；单号缺省 `PO + yyyyMMddHHmmssSSS + 2 位随机`；状态 DRAFT。
- **采购收货**：仅 DRAFT 可收货；逐条调用 `inventoryService.stockIn(..., "PURCHASE", orderId, ...)`；置 RECEIVED + receivedTime；整体事务。
- **销售下单**：客户名称/仓库/明细必填且存在；单价缺省取物料售价；单号缺省 `SO...`；状态 DRAFT。
- **销售发货**：仅 DRAFT 可发货；逐条调用 `inventoryService.stockOut(..., "SALE", orderId, ...)`；任一明细库存不足抛异常 → 事务回滚（已扣减的前序明细也回滚），单据保持 DRAFT；全部成功后置 SHIPPED + shippedTime。
- **采购退货出库**：仅 DRAFT 可退货；逐条 `stockOut(..., "PURCHASE_RETURN", id, ...)`（库存不足整体回滚）；置 RETURNED + returnedTime。
- **销售退货入库**：仅 DRAFT 可退货；逐条 `stockIn(..., "SALE_RETURN", id, ...)`；置 RETURNED + returnedTime。
- **库存调拨**：源仓与目标仓必须存在且不同；仅 DRAFT 可完成；逐条源仓 `stockOut("TRANSFER")` + 目标仓 `stockIn("TRANSFER")` 同事务，任一失败整体回滚；置 DONE + transferredTime。
- **库存盘点**：建单时按仓库现存库存生成账面快照（bookQty）；仅 DRAFT 可 `updateItems` 录入实盘数；完成时逐行按 `actualQty - bookQty` 差异做盘盈（stockIn）/盘亏（stockOut，`refType=STOCKTAKE`）并置 DONE。
- **取消/删除**：仅 DRAFT 可取消（→ CANCELLED）或删除（连明细）；非草稿抛业务异常。
- 业务异常经 `ErpExceptionAdvice`（`@Order(HIGHEST_PRECEDENCE)`）转为 `Result.fail(msg).code(code)`，HTTP 200 + 信封 `success=false`。


## 4.1 上线安全与并发（2026-12 加固）

- **管理端鉴权**：`z-erp-admin` 的 `admin/auth` 提供 `/api/auth/login`（凭据仅环境变量 `ZERP_ADMIN_USERNAME/ZERP_ADMIN_PASSWORD`，未配置 fail-closed 503；常量时间比较；按 IP 5 次/分钟限流）、`/api/auth/logout`；`TokenAuthInterceptor` 拦截 `/api/**`（登录/登出除外），无有效 token 返回 HTTP 401 + `{"success":false,"code":401,...}`；token 内存存储 12h 过期，多实例需换共享存储。
- **健康检查**：`GET /health` 免鉴权，校验应用 + 数据库连通性（200/503）；Dockerfile HEALTHCHECK 指向 `/health`。
- **异常出口**：`ErpExceptionAdvice` 补齐参数错误、唯一约束冲突、未知 API 404、兜底 500（只记日志不泄漏堆栈）。
- **z-ext 默认关闭**：`application.yml` 默认 `z.ext.admin/console/preset/http/hook/adapter/async` 全部 false。
- **库存并发**：`ErpInventoryServiceImpl.stockIn/stockOut` 带 `@Transactional`，先 `ErpMaterialMapper.selectIdForUpdate` 锁物料行串行化同物料变更，再 `ErpInventoryMapper.selectForUpdate` 锁定读库存行（含库存不足校验），避免并发出库超卖、首次入库重复插行、REPEATABLE_READ 旧快照覆盖。
- **单据状态机并发**：采购/销售/采退/销退/调拨/盘点的收货、发货、退货、完成、取消、删除均改为 `UpdateWrapper` 条件更新（`WHERE id=? AND status='DRAFT'`）先行抢占并获取行锁，失败回滚；明细按 `material_id` 升序处理降低死锁概率；盘点 `updateItems` 先条件更新 `update_time` 占锁与完成/取消互斥；冲突报错用 `FOR UPDATE` 当前读取最新状态。

## 5. 前端

- `ERPApp` 按 `pathname` 推导挂载前缀（正则 `/(?:z-)?erp(?=\/|$)`），切相对段 `switch` 分发；进模块先探 `dashboardApi.stats()`，探测中显示 `LoadingState`、后端不可达显示 `ErrorState`（带重试）（`/docs` 除外）。
- 接口层走 `createRequest`（@yuku123/z-frontend-common）：自动解包 `{code,data,message}`、附带 `Authorization: Bearer`。
- 规范落地（lead 008）：列表页四态齐全（首屏骨架 `LoadingState`、错误 `ErrorState` + 重试、空态三档含「清空过滤」）、分页统一 `DEFAULT_PAGINATION`（pageSize 20）、新建/编辑统一 `CrudModal`（`spec.tsx`：`maskClosable=false`、提交 loading、`isFieldsTouched` 未保存确认、关闭 resetFields）、删除/状态流转 Popconfirm 带实体名与后果描述、失败统一 `Modal.error`、表格 `size="small"` + `scroll={{x:'max-content'}}` + 操作列 `fixed:'right'`、总览卡片 auto-fill 网格。
- suit 壳：共享 `LoginPage`（无 `mockAuth`，走真实 `POST /api/auth/login`，凭据由后端 `ZERP_ADMIN_USERNAME/ZERP_ADMIN_PASSWORD` 环境变量校验）、`ProtectedShell` 鉴权壳、`NotFound` 用 `EmptyState`、首页欢迎语 + 版本/模块数 Tag + auto-fill 快捷入口卡、`main.tsx` 注入 `antdTheme` + `blocks.css`。
- 构建：`z-erp-admin` 的 `frontend-maven-plugin` 安装 node v22.14.0 → `npm run build`（先构组件包再构 suit）→ `maven-resources-plugin` 把 `dist/` 复制进 `target/classes/static/` → `spring-boot-maven-plugin repackage`。
