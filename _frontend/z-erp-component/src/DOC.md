# z-erp 组件包

`@yuku123/z-erp-component` 是 z-erp 进销存的前端组件层，提供 11 个业务子页面（总览 / 物料 / 供应商 / 仓库 / 库存 / 采购单 / 销售单 / 采购退货 / 销售退货 / 库存调拨 / 库存盘点）以及对应 API 客户端。可分为两种形态接入：

- **独立壳**：`@yuku123/z-erp-suit`（dev 端口 3019，代理 `/api` → `http://localhost:8085`）
- **宿主挂载**：把组件包 `routes` 挂到宿主路由表，路径 `/z-erp/*`

## 安装与引入

```ts
import { ERPApp, configureErp, ERP_SUB_MENU } from '@yuku123/z-erp-component';
// 或只引页面清单（零依赖）
import { routes, componentVersion } from '@yuku123/z-erp-component/pages';
```

`configureErp({ apiBase })` 可覆写默认的 `/api` 前缀（例如独立部署到其它域名）。

## 路由

| 路径 | 子页 | 说明 |
| --- | --- | --- |
| `/z-erp/dashboard` | 总览 | 物料/供应商/仓库/库存量/低库存预警/采购销售/退货/调拨/盘点汇总/最近流水 |
| `/z-erp/materials` | 物料管理 | 物料编码/名称/分类/规格/单位/售价/成本价/安全库存 |
| `/z-erp/suppliers` | 供应商 | 供应商档案 |
| `/z-erp/warehouses` | 仓库管理 | 仓库档案 |
| `/z-erp/inventory` | 库存管理 | 库存查询 + 手工入库/出库 + 库存流水 |
| `/z-erp/purchase` | 采购单 | 新建采购单 → 收货入库（自动加库存 + IN 流水）/ 取消 / 删除草稿 |
| `/z-erp/sales` | 销售单 | 新建销售单 → 发货出库（校验库存并扣减 + OUT 流水，不足整体回滚）/ 取消 / 删除草稿 |
| `/z-erp/purchase-return` | 采购退货 | 新建采购退货单 → 退货出库（扣减库存 + OUT 流水）/ 取消 / 删除草稿 |
| `/z-erp/sales-return` | 销售退货 | 新建销售退货单 → 退货入库（增加库存 + IN 流水）/ 取消 / 删除草稿 |
| `/z-erp/transfer` | 库存调拨 | 新建调拨单 → 完成调拨（源仓 OUT + 目标仓 IN）/ 取消 / 删除草稿 |
| `/z-erp/stocktake` | 库存盘点 | 新建盘点单（账面快照）→ 录入实盘 → 完成盘点（盘盈 IN / 盘亏 OUT）/ 取消 / 删除草稿 |
| `/z-erp/docs` | 组件文档 | 本页 |

## API 客户端

所有请求走 `@yuku123/z-frontend-common` 的 `createRequest({ baseURL: '/api', unauthorizedRedirect })`（`unauthorizedRedirect` 按 `BASE_URL` 前缀指向 `/z-erp/login`），自动解包 `{code, success, message, data}` 信封并携带 `Authorization: Bearer <token>`；HTTP 401 时清登录态并跳回登录页。登录页走真实后端 `POST /api/auth/login`（返回 `{token, user}`），无 mock 登录开关。

| 导出 | 说明 |
| --- | --- |
| `materialApi` | `/api/erp/material` 列表/详情/新增/更新/删除 |
| `supplierApi` | `/api/erp/supplier` 列表/详情/新增/更新/删除 |
| `warehouseApi` | `/api/erp/warehouse` 列表/详情/新增/更新/删除 |
| `inventoryApi` | `/api/erp/inventory` 库存列表/查询/手工入库/手工出库/流水 |
| `purchaseApi` | `/api/erp/purchase` 列表/详情/新增/收货/取消/删除 |
| `salesApi` | `/api/erp/sales` 列表/详情/新增/发货/取消/删除 |
| `purchaseReturnApi` | `/api/erp/purchase-return` 列表/详情/新增/退货出库/取消/删除 |
| `salesReturnApi` | `/api/erp/sales-return` 列表/详情/新增/退货入库/取消/删除 |
| `stockTransferApi` | `/api/erp/stock-transfer` 列表/详情/新增/完成调拨/取消/删除 |
| `stocktakeApi` | `/api/erp/stocktake` 列表/详情/新增/录入实盘/完成盘点/取消/删除 |
| `dashboardApi` | `/api/erp/dashboard/stats` 总览统计 |

## 核心业务约束

- 采购单状态：`DRAFT`（草稿）→ `RECEIVED`（收货，写入库存与 IN 流水）；草稿可 `CANCELLED` 或删除。
- 销售单状态：`DRAFT`（草稿）→ `SHIPPED`（发货，扣减库存并写 OUT 流水）；库存不足时整个发货事务回滚，订单保持草稿。
- 采购退货单：`DRAFT` → `RETURNED`（退货出库，扣减库存并写 OUT 流水，`refType=PURCHASE_RETURN`）；库存不足整体回滚。
- 销售退货单：`DRAFT` → `RETURNED`（退货入库，增加库存并写 IN 流水，`refType=SALE_RETURN`）。
- 库存调拨单：`DRAFT` → `DONE`（源仓 OUT + 目标仓 IN，两条 `refType=TRANSFER` 流水；同一事务，任一失败整体回滚）。
- 库存盘点单：`DRAFT`（录入实盘，`updateItems`）→ `DONE`（按差异盘盈 IN / 盘亏 OUT，`refType=STOCKTAKE`）。
- 库存唯一维度：`(warehouse_id, material_id)`；每次出入库都会生成一条库存流水，记录 `beforeQty → afterQty`。
- 物料存在安全库存阈值，总库存低于阈值时在总览中计入低库存预警。

## 目录结构

```
src/
  menu.ts            子页菜单清单（零依赖 ./menu 入口）
  erpBase.ts         从 pathname 反推挂载前缀
  spec.tsx           统一弹窗（CrudModal）与错误文案提取（errText）
  services/api.ts    API 客户端与类型
  pages/             11 个业务子页面 + Dashboard + ComponentDoc
  ERPApp.tsx         按挂载前缀切段分发
  pages.tsx          routes / appMeta / menuItems（./pages 入口）
  index.ts           桶导出（. 入口）
  DOC.md             本文档（编译期 ?raw 嵌入 ComponentDoc）
```

## 品牌

- 品牌名：z-erp 进销存
- 主色：`#0f766e`（青绿），渐变 `#0f766e → #14b8a6`
- 图标：`_frontend/z-erp-suit/public/icon.png`（1024×1024 真 PNG，圆角方形渐变底 + 白色堆叠货箱/上行箭头）
- 接线：`AppLayout appIcon={{ icon: <img src="/icon.png" ... />, color: '#0f766e', label: 'z-erp 进销存' }}`
- 前端遵循 lead《008_前端开发规范》：四态（`LoadingState` / `ErrorState` / 空态三档）、列表分页统一走 `DEFAULT_PAGINATION`、新建/编辑统一走 `CrudModal`（防误关 / 未保存确认 / 提交 loading）、失败统一 `Modal.error`。
