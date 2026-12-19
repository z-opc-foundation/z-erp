import React, { createContext, useContext } from 'react';
import { useLocation } from 'react-router-dom';

/**
 * 从当前 pathname 反推本组件的挂载前缀（如 /z-erp 或 /product/erp）。
 */
export function erpBase(pathname: string): string {
    const m = pathname.match(/^(.*?)\/(?:z-)?erp(?=\/|$)/);
    return m ? m[0] : '';
}

export const ErpBaseContext = createContext<string | null>(null);

/** 页面内导航统一从 {@link useErpBase} 取挂载前缀。 */
export function useErpBase(): string {
    const ctx = useContext(ErpBaseContext);
    const { pathname } = useLocation();
    return ctx ?? erpBase(pathname);
}

export function ErpBaseProvider({ base, children }: { base: string; children: React.ReactNode }) {
    return React.createElement(ErpBaseContext.Provider, { value: base }, children);
}
