# z-erp 组件包

`@yuku123/z-erp-component` 是 z-erp 进销存的前端组件层，提供 7 个子页面（总览 / 物料 / 供应商 / 仓库 / 库存 / 采购单 / 销售单）以及对应 API 客户端。可分为两种形态接入：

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
| `/z-erp/dashboard` | 总览 | 物料/供应商/仓库/库存量/低库存预警/采购销售汇总/最近流水 |
| `/z-erp/materials` | 物料管理 | 物料编码/名称/分类/规格/单位/售价/成本价/安全库存 |
| `/z-erp/suppliers` | 供应商 | 供应商档案 |
| `/z-erp/warehouses` | 仓库管理 | 仓库档案 |
| `/z-erp/inventory` | 库存管理 | 库存查询 + 手工入库/出库 + 库存流水 |
| `/z-erp/purchase` | 采购单 | 新建采购单 → 收货入库（自动加库存 + IN 流水）/ 取消 / 删除草稿 |
| `/z-erp/sales` | 销售单 | 新建销售单 → 发货出库（校验库存并扣减 + OUT 流水，不足整体回滚）/ 取消 / 删除草稿 |
| `/z-erp/docs` | 组件文档 | 本页 |

## API 客户端

所有请求走 `@yuku123/z-frontend-common` 的 `createRequest({ baseURL: '/api' })`，自动解包 `{code, success, message, data}` 信封并携带 `Authorization: Bearer <token>`。

| 导出 | 说明 |
| --- | --- |
| `materialApi` | `/api/erp/material` 列表/详情/新增/更新/删除 |
| `supplierApi` | `/api/erp/supplier` 列表/详情/新增/更新/删除 |
| `warehouseApi` | `/api/erp/warehouse` 列表/详情/新增/更新/删除 |
| `inventoryApi` | `/api/erp/inventory` 库存列表/查询/手工入库/手工出库/流水 |
| `purchaseApi` | `/api/erp/purchase` 列表/详情/新增/收货/取消/删除 |
| `salesApi` | `/api/erp/sales` 列表/详情/新增/发货/取消/删除 |
| `dashboardApi` | `/api/erp/dashboard/stats` 总览统计 |

## 核心业务约束

- 采购单状态：`DRAFT`（草稿）→ `RECEIVED`（收货，写入库存与 IN 流水）；草稿可 `CANCELLED` 或删除。
- 销售单状态：`DRAFT`（草稿）→ `SHIPPED`（发货，扣减库存并写 OUT 流水）；库存不足时整个发货事务回滚，订单保持草稿。
- 库存唯一维度：`(warehouse_id, material_id)`；每次出入库都会生成一条库存流水，记录 `beforeQty → afterQty`。
- 物料存在安全库存阈值，总库存低于阈值时在总览中计入低库存预警。

## 目录结构

```
src/
  menu.ts            子页菜单清单（零依赖 ./menu 入口）
  erpBase.ts         从 pathname 反推挂载前缀
  services/api.ts    API 客户端与类型
  pages/             7 个子页面 + ComponentDoc
  ERPApp.tsx         按挂载前缀切段分发
  pages.tsx          routes / appMeta / menuItems（./pages 入口）
  index.ts           桶导出（. 入口）
  DOC.md             本文档（编译期 ?raw 嵌入 ComponentDoc）
```
