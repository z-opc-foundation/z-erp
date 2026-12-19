import type { ComponentType } from 'react';
import ERPApp from './ERPApp';

export { configureErp } from './services/api';
export { default as ComponentDoc } from './pages/ComponentDoc';
/** 主壳接线用的统一名（与 ComponentDoc 指向同一组件）。 */
export { default as ComponentDocPage } from './pages/ComponentDoc';
/** 本组件包版本（宿主版本号走这里，不硬编码）。 */
export { version as componentVersion } from '../package.json';

export interface DomainRoute {
    path: string;
    title: string;
    order?: number;
    icon?: ComponentType;
    Component: ComponentType;
}

export const routes: DomainRoute[] = [
    { path: '/z-erp/*', title: 'ERP 进销存', order: 885, Component: ERPApp },
];

export const appMeta = { title: 'z-erp 进销存', short: 'z-erp' };

export const menuItems = [
    { key: '/z-erp', label: 'ERP 进销存' },
];

// 子页菜单清单的真相在 ./menu（零依赖入口），这里只做再导出。
export { ERP_SUB_MENU, type ErpSubMenuItem } from './menu';
