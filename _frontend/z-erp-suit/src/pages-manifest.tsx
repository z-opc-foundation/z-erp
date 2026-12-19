import type { ComponentType, ReactNode } from 'react'
import {
    AppstoreOutlined,
    ContainerOutlined,
    DashboardOutlined,
    HomeOutlined,
    ReadOutlined,
    RestOutlined,
    RollbackOutlined,
    SafetyCertificateOutlined,
    SendOutlined,
    ShopOutlined,
    ShoppingCartOutlined,
    SwapOutlined,
    SwapRightOutlined,
} from '@ant-design/icons'
import HomePage from './HomePage'
import { routes } from '@yuku123/z-erp-component/pages'

export interface MenuItem { key: string; label: string; icon: ReactNode; desc?: string }
export interface RouteEntry { path: string; Component: ComponentType }

const P = import.meta.env.BASE_URL.replace(/\/$/, '')
export const menuItems: MenuItem[] = [
    { key: `${P}/z-erp/home`, label: '首页', icon: <HomeOutlined /> },
    { key: `${P}/z-erp/dashboard`, label: 'ERP 总览', icon: <DashboardOutlined />, desc: '库存/采购/销售统计总览' },
    { key: `${P}/z-erp/materials`, label: '物料管理', icon: <AppstoreOutlined />, desc: '物料编码/规格/价格维护' },
    { key: `${P}/z-erp/suppliers`, label: '供应商', icon: <ShopOutlined />, desc: '供应商档案维护' },
    { key: `${P}/z-erp/warehouses`, label: '仓库管理', icon: <ContainerOutlined />, desc: '仓库档案维护' },
    { key: `${P}/z-erp/inventory`, label: '库存管理', icon: <SwapOutlined />, desc: '库存查询/出入库/流水' },
    { key: `${P}/z-erp/purchase`, label: '采购单', icon: <ShoppingCartOutlined />, desc: '采购下单与收货入库' },
    { key: `${P}/z-erp/sales`, label: '销售单', icon: <SendOutlined />, desc: '销售下单与发货出库' },
    { key: `${P}/z-erp/purchase-return`, label: '采购退货', icon: <RollbackOutlined />, desc: '采购退货单与退货出库' },
    { key: `${P}/z-erp/sales-return`, label: '销售退货', icon: <RestOutlined />, desc: '销售退货单与退货入库' },
    { key: `${P}/z-erp/transfer`, label: '库存调拨', icon: <SwapRightOutlined />, desc: '仓库间库存调拨' },
    { key: `${P}/z-erp/stocktake`, label: '库存盘点', icon: <SafetyCertificateOutlined />, desc: '账面实盘比对与差异调整' },
    // 组件文档恒为末项
    { key: `${P}/z-erp/docs`, label: '组件文档', icon: <ReadOutlined />, desc: '本组件包说明' },
]

export const routeTable: RouteEntry[] = [
    { path: `${P}/z-erp/home`, Component: HomePage },
    { path: `${P}/z-erp/*`, Component: routes[0].Component },
]

export const LOGIN_PATH = `${P}/z-erp/login`
