import React, { useEffect, useState } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import Dashboard from './pages/Dashboard';
import MaterialList from './pages/MaterialList';
import SupplierList from './pages/SupplierList';
import WarehouseList from './pages/WarehouseList';
import InventoryList from './pages/InventoryList';
import PurchaseList from './pages/PurchaseList';
import SalesList from './pages/SalesList';
import PurchaseReturnList from './pages/PurchaseReturnList';
import SalesReturnList from './pages/SalesReturnList';
import StockTransferList from './pages/StockTransferList';
import StocktakeList from './pages/StocktakeList';
import ComponentDoc from './pages/ComponentDoc';
import { dashboardApi } from './services/api';
import { ErrorState, LoadingState } from '@yuku123/z-frontend-common/ui';
import { erpBase, ErpBaseProvider } from './erpBase';

/**
 * z-erp 进销存路由. 路径: /z-erp/*
 *
 * 按挂载前缀切相对段自己分发（不用嵌套 <Routes>），两种宿主形态表现一致。
 * 进模块先探 dashboardApi.stats()，后端不可达时显示提示而不是刷屏 404；
 * /docs 只读编译期嵌入的 DOC.md，不探后端。
 */
const ERPApp: React.FC<{ mountPath?: string }> = ({ mountPath }) => {
    const [backend, setBackend] = useState<'checking' | 'ok' | 'missing'>('checking');
    const { pathname } = useLocation();
    const base = mountPath ?? erpBase(pathname);
    const isDocs = /\/docs\/?$/.test(pathname);

    const [probeEpoch, setProbeEpoch] = useState(0);

    useEffect(() => {
        if (isDocs) return;
        let cancelled = false;
        setBackend('checking');
        dashboardApi
            .stats()
            .then(() => {
                if (!cancelled) setBackend('ok');
            })
            .catch(() => {
                if (!cancelled) setBackend('missing');
            });
        return () => {
            cancelled = true;
        };
    }, [isDocs, probeEpoch]);

    let content: React.ReactNode;
    if (isDocs) {
        content = <ComponentDoc />;
    } else if (backend === 'checking') {
        content = <LoadingState variant="detail" rows={4} />;
    } else if (backend === 'missing') {
        content = (
            <ErrorState
                variant="full"
                title="z-erp 后端暂不可达"
                description="请确认 z-erp-admin 已启动（默认端口 8085），或稍后重试。"
                onRetry={() => setProbeEpoch((n) => n + 1)}
                retryText="重试连接"
            />
        );
    } else {
        const rel = (base && pathname.startsWith(base)
            ? pathname.slice(base.length)
            : '/dashboard'
        ).replace(/^\/+|\/+$/g, '');
        const [head] = rel.split('/');

        switch (head) {
            case '':
            case 'dashboard':
                content = <Dashboard />;
                break;
            case 'materials':
                content = <MaterialList />;
                break;
            case 'suppliers':
                content = <SupplierList />;
                break;
            case 'warehouses':
                content = <WarehouseList />;
                break;
            case 'inventory':
                content = <InventoryList />;
                break;
            case 'purchase':
                content = <PurchaseList />;
                break;
            case 'sales':
                content = <SalesList />;
                break;
            case 'purchase-return':
                content = <PurchaseReturnList />;
                break;
            case 'sales-return':
                content = <SalesReturnList />;
                break;
            case 'transfer':
                content = <StockTransferList />;
                break;
            case 'stocktake':
                content = <StocktakeList />;
                break;
            default:
                content = <Navigate to={`${base}/dashboard`} replace />;
        }
    }
    return <ErpBaseProvider base={base}>{content}</ErpBaseProvider>;
};

export default ERPApp;
