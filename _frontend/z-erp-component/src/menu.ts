/**
 * z-erp 子页菜单清单（纯数据、零依赖入口 dist/menu.js）。
 *
 * 宿主侧栏引用它不沾任何 React 代码；key 与 ERPApp 内 switch(head) 的分发段一一对应。
 */
export interface ErpSubMenuItem {
    /** 相对挂载前缀的子路径段（与 ERPApp 路由分发段一致） */
    key: string;
    label: string;
    title?: string;
}

export const ERP_SUB_MENU: ErpSubMenuItem[] = [
    { key: 'dashboard', label: 'ERP 总览', title: '库存/采购/销售统计总览' },
    { key: 'materials', label: '物料管理', title: '物料编码/规格/价格维护' },
    { key: 'suppliers', label: '供应商', title: '供应商档案维护' },
    { key: 'warehouses', label: '仓库管理', title: '仓库档案维护' },
    { key: 'inventory', label: '库存管理', title: '库存查询/出入库/流水' },
    { key: 'purchase', label: '采购单', title: '采购下单与收货入库' },
    { key: 'sales', label: '销售单', title: '销售下单与发货出库' },
    { key: 'purchase-return', label: '采购退货', title: '采购退货单与退货出库' },
    { key: 'sales-return', label: '销售退货', title: '销售退货单与退货入库' },
    { key: 'transfer', label: '库存调拨', title: '仓库间库存调拨' },
    { key: 'stocktake', label: '库存盘点', title: '账面实盘比对与差异调整' },
];
