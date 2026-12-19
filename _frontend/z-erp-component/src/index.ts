export * from './services/api';
export { default as ERPApp } from './ERPApp';
// 子页菜单清单（宿主侧栏引用，别在宿主手抄一份）。
export { ERP_SUB_MENU, type ErpSubMenuItem } from './pages';
export { default as ComponentDoc } from './pages/ComponentDoc';
// 主壳接线用的统一名（各包主入口统一导出 ComponentDocPage）。
export { default as ComponentDocPage } from './pages/ComponentDoc';
import ERPAppDefault from './ERPApp';
export default ERPAppDefault;
