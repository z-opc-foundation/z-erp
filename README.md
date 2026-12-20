# z-erp

> 进销存（ERP）—— 物料 / 供应商 / 仓库 / 库存 / 库存流水 / 采购单 / 销售单 / 采购退货 / 销售退货 / 库存调拨 / 库存盘点 17 表 + 总览统计，一个依赖拿到全套 `/api/erp/**` 与 `/z-erp/*` 前端面；采购收货入库、销售发货、退货出入库、调拨与盘点差异调整全部校验库存并走事务回滚。

---

## 基本信息

| 字段 | 值 |
|------|-----|
| **仓库** | `z-erp`（根 POM `packaging=pom`，聚合 3 个模块：core / web / admin） |
| **Maven 坐标** | `io.github.yuku123:z-erp` / `:z-erp-core` / `:z-erp-web` / `:z-erp-admin` |
| **当前版本** | `1.0.0`（根 POM `<revision>` + `flatten-maven-plugin:1.7.3` oss 模式） |
| **父项目** | `io.github.yuku123:z-boot-parent:1.2.6`（`<relativePath/>`） |
| **Java / Spring** | Java 17 · Spring Boot 3.5.x（由父链下发） |
| **默认端口** | `8085`（`z-erp-admin` 可执行管理端）；前端 suit dev `3019` |
| **前端包** | `@yuku123/z-erp-component`（组件包）+ `@yuku123/z-erp-suit`（独立壳，private） |
| **License** | MIT |

---

## 能力清单

| 能力 | 类 | 说明 |
|------|----|------|
| 物料管理 | `ErpMaterialServiceImpl` · `MaterialController` | CRUD + keyword/category/status 筛选；物料编码唯一；安全库存阈值 |
| 供应商 | `ErpSupplierServiceImpl` · `SupplierController` | CRUD + keyword/status 筛选；供应商编码唯一 |
| 仓库管理 | `ErpWarehouseServiceImpl` · `WarehouseController` | CRUD + keyword/status 筛选；仓库下有库存记录时拒绝删除 |
| 库存管理 | `ErpInventoryServiceImpl` · `InventoryController` | 库存列表/单仓单物料查询；手工入库/出库（校验库存充足）；流水按仓库/物料/类型筛选 |
| 采购单 | `ErpPurchaseOrderServiceImpl` · `PurchaseOrderController` | 下单 DRAFT → 收货入库 RECEIVED（逐条写库存 + IN 流水，事务）/ 取消 / 仅草稿可删；自动单号 `PO...` 与金额汇总 |
| 销售单 | `ErpSalesOrderServiceImpl` · `SalesOrderController` | 下单 DRAFT → 发货出库 SHIPPED（**校验库存充足后逐条扣减 + OUT 流水，事务，不足整体回滚**）/ 取消 / 仅草稿可删；自动单号 `SO...` 与金额汇总 |
| 采购退货 | `ErpPurchaseReturnServiceImpl` · `PurchaseReturnController` | 退货单 DRAFT（`PR...`）→ 退货出库 RETURNED（逐条扣库存 + OUT 流水 `PURCHASE_RETURN`，库存不足整体回滚）/ 取消 / 仅草稿可删 |
| 销售退货 | `ErpSalesReturnServiceImpl` · `SalesReturnController` | 退货单 DRAFT（`SR...`）→ 退货入库 RETURNED（逐条加库存 + IN 流水 `SALE_RETURN`）/ 取消 / 仅草稿可删 |
| 库存调拨 | `ErpStockTransferServiceImpl` · `StockTransferController` | 调拨单 DRAFT（`TR...`，源仓≠目标仓）→ 完成调拨 DONE（源仓 OUT + 目标仓 IN 写两条 `TRANSFER` 流水，事务）/ 取消 / 仅草稿可删 |
| 库存盘点 | `ErpStocktakeServiceImpl` · `StocktakeController` | 盘点单 DRAFT（`ST...`，按仓库库存生成账面快照）→ 录入实盘数（刷新差异）→ 完成盘点 DONE（盘盈 IN / 盘亏 OUT 写 `STOCKTAKE` 流水）/ 取消 / 仅草稿可删 |
| 总览统计 | `ErpDashboardServiceImpl` · `DashboardController` | 物料/供应商/仓库数、库存总量、低库存预警清单、采购/销售按状态计数与金额、采购/销售退货按状态计数与金额、调拨/盘点按状态计数、出入库总量、最近 5 条流水 |
| 模块装配 | `ErpAutoConfiguration` · `ErpModuleDataSource` · `ErpTransactionManagerConfig` · `AutoConfiguration.imports` | 宿主无需 `@ComponentScan`；`dataSourceErp` + `sqlSessionFactoryErp` + `transactionManagerErp` + `@MapperScan` |
| 异常透传 | `ErpExceptionAdvice` | 最高优先级 `@RestControllerAdvice`，`ErpBusinessException` 原样透传 code/message |
| 管理端鉴权 | `ErpAuthController` · `TokenAuthInterceptor` · `TokenStore` | `POST /api/auth/login`（凭据仅环境变量，fail-closed；常量时间比较；按 IP 限流 5 次/分钟）签发 12h token；`/api/**` 全量校验 `Authorization: Bearer`；`POST /api/auth/logout` 撤销 |
| 健康检查 | `HealthController` | `GET /health` 免鉴权，校验应用 + 数据库连通性（200 UP / 503 DOWN），供 Docker HEALTHCHECK 与负载均衡探活 |
| 并发安全 | `ErpInventoryServiceImpl` · 各单据 Service | 库存变更先锁物料行再锁定读库存行（`FOR UPDATE`），并发出库不超卖、首次入库不重复插行；采购收货/销售发货/采购退货/销售退货/调拨/盘点完成/取消/删除均为条件更新（CAS）+ 事务，并发重复操作只有一笔成功，库存与流水随事务整体回滚 |

---

## 项目结构

```
z-erp/
├── pom.xml
├── z-erp-core/     # entity / mapper / service 接口与实现 / ErpBusinessException
├── z-erp-web/      # Controller + DTO + AutoConfiguration + DataSource + TransactionManager + ExceptionAdvice + imports
├── z-erp-admin/    # ZErpAdminApplication + ErpWebMvcConfig(SPA) + application.yml + H2 集成测试
├── _frontend/
│   ├── z-erp-component/   # @yuku123/z-erp-component（pages + menu + DOC）
│   └── z-erp-suit/        # 独立运行壳（dev 3019，/api → 8085），不发布
├── _doc/
│   ├── 001_arch/          # 架构与接口文档
│   └── 002_deploy/init/   # MySQL DDL
├── build-tools/           # safe-vite-plugin.mjs
├── Dockerfile
├── LICENSE (MIT)
├── push.sh
└── README.md
```

---

## 快速开始

### 1. 初始化数据库（MySQL 8）

```bash
mysql -h 127.0.0.1 -uroot -p -e "CREATE DATABASE IF NOT EXISTS z_erp DEFAULT CHARSET utf8mb4;"
mysql -h 127.0.0.1 -uroot -p z_erp < _doc/002_deploy/init/schema.sql
```

### 2. 构建（含前端打包进 fat jar）

```bash
# 需要 JDK 17 + Maven 3.9+
mvn -DskipTests package
java -jar z-erp-admin/target/z-erp-admin-1.0.0.jar
```

访问 `http://localhost:8085/z-erp/`。

**环境变量（上线必配）**：

| 变量 | 说明 |
|------|------|
| `ZERP_ADMIN_USERNAME` / `ZERP_ADMIN_PASSWORD` | 管理端登录账号/口令。**未配置时登录接口 fail-closed（返回 503 拒绝登录）**；仓库内不落任何默认口令 |
| `ZERP_DB_HOST/PORT/NAME/USER/PASSWORD` | 数据源（默认 `127.0.0.1:3306/z_erp root 空密码`） |
| `ZEXT_ADMIN_ENABLED` / `ZEXT_CONSOLE_ENABLED` / `ZEXT_PRESET_ENABLED` | 默认 `false`（z-ext 嵌入管理面/控制台注册/扩展点关闭，避免生产暴露未鉴权端点；非必要不要打开） |

健康检查：`GET /health`（免鉴权，返回 `{"app":"z-erp","status":"UP","db":"UP"}`，数据库不可达时 503）；Dockerfile `HEALTHCHECK` 已指向 `/health`。

### 3. 本地开发

```bash
# 后端
mvn -pl z-erp-admin -am spring-boot:run -DskipTests   # 或 IDE 跑 ZErpAdminApplication

# 前端（dev 代理 /api → localhost:8085）
cd _frontend/z-erp-component && npm install --registry=https://registry.npmjs.org && npm run build
cd ../z-erp-suit && npm install --registry=https://registry.npmjs.org && npx vite
# 访问 http://localhost:3019/z-erp/
```

登录走真实后端接口：登录页 `POST /api/auth/login` → 后端校验 `ZERP_ADMIN_USERNAME/PASSWORD` 并签发 token（前端不再有 mock 登录开关）。本地跑后端时同样需要通过环境变量提供账号：

```bash
export ZERP_ADMIN_USERNAME=admin ZERP_ADMIN_PASSWORD='<本地口令>'
mvn -pl z-erp-admin -am spring-boot:run -DskipTests
```

token 存 `localStorage.token`，所有 `/api/**` 自动带 `Authorization: Bearer`；任一接口返回 HTTP 401（token 过期/无效）时自动清登录态并跳回 `/z-erp/login`。

### 4. 测试

```bash
mvn test   # z-erp-admin 的 ErpIsolatedWriteChainTest：H2 内存库 + 真实 HTTP 全链路
```

测试覆盖：登录鉴权（无 token 401、伪造 token 401、错口令 401、同 IP 5 次失败限流 429、登出失效、未知 API 404）、`/health`、建物料/供应商/仓库 → 采购下单 → 收货入库（库存 + IN 流水）→ 销售下单 → 发货扣减（OUT 流水）→ 库存不足发货被拒且订单保持 DRAFT → 多行部分不足整体回滚 → 取消/删除草稿 → 总览统计 → 手工出库/仓库删除保护 → 采购退货/销售退货/调拨/盘点链路 → 并发出库不超卖（20 并发出 1、库存 10 恰好成功 10 笔）→ 并发重复收货/发货只成功一笔。

---

## 接入宿主

```xml
<dependency>
  <groupId>io.github.yuku123</groupId>
  <artifactId>z-erp-web</artifactId>
  <version>1.0.0</version>
</dependency>
```

宿主 `application.yml` 配 `z.base.db.erp.*`（或回落 `z.base.db.default.*`）；业务 bean 由 `AutoConfiguration.imports` 以 FQCN 注册，不依赖 `@ComponentScan`。前端挂 `@yuku123/z-erp-component/pages` 的 `routes`（`/z-erp/*`），侧栏菜单引 `@yuku123/z-erp-component/menu` 的 `ERP_SUB_MENU`。

注意：`@Transactional(transactionManager = "transactionManagerErp")` 绑定本模块数据源；宿主若排除了 `DataSourceTransactionManagerAutoConfiguration`，`ErpTransactionManagerConfig` 会提供该事务管理器。

---

## License

[MIT](./LICENSE) © z-opc-foundation
