/**
 * z-erp API client。
 *
 * 统一走 @yuku123/z-frontend-common 的 createRequest：
 * - 自动解包后端 Result 信封 {code, data, message}（code===200 返回 data，否则 reject）
 * - 自动携带 localStorage.token 作为 Authorization: Bearer
 * - 401 时清 token 并跳登录
 *
 * 默认 baseURL = '/api'（suit 通过 vite proxy 转到 z-erp-admin），
 * 可用 configureErp({ apiBase }) 覆写。
 */
import { createRequest } from '@yuku123/z-frontend-common';

const request = createRequest({ baseURL: '/api' });

export function configureErp(config?: { apiBase?: string }) {
    if (config && config.apiBase !== undefined) {
        request.defaults.baseURL = config.apiBase;
    }
}

export interface ErpMaterial {
    id?: number;
    code: string;
    name: string;
    category?: string;
    spec?: string;
    unit?: string;
    price?: number;
    costPrice?: number;
    safetyStock?: number;
    status?: string;
    remark?: string;
    createTime?: string;
    updateTime?: string;
}

export interface ErpSupplier {
    id?: number;
    code: string;
    name: string;
    contactName?: string;
    phone?: string;
    email?: string;
    address?: string;
    status?: string;
    remark?: string;
}

export interface ErpWarehouse {
    id?: number;
    code: string;
    name: string;
    location?: string;
    keeper?: string;
    status?: string;
    remark?: string;
}

export interface ErpInventory {
    id?: number;
    warehouseId: number;
    materialId: number;
    quantity: number;
    createTime?: string;
    updateTime?: string;
}

export interface ErpStockRecord {
    id?: number;
    warehouseId: number;
    materialId: number;
    recordType: string;
    quantity: number;
    beforeQty?: number;
    afterQty?: number;
    refType?: string;
    refId?: number;
    remark?: string;
    operator?: string;
    createTime?: string;
}

export interface ErpOrderItemCommand {
    materialId: number;
    quantity: number;
    unitPrice?: number;
}

export interface ErpPurchaseOrder {
    id?: number;
    orderNo?: string;
    supplierId: number;
    warehouseId: number;
    status?: string;
    totalAmount?: number;
    remark?: string;
    owner?: string;
    receivedTime?: string;
    createTime?: string;
    updateTime?: string;
}

export interface ErpPurchaseItem {
    id?: number;
    orderId?: number;
    materialId: number;
    quantity: number;
    unitPrice?: number;
    amount?: number;
}

export interface ErpPurchaseOrderDetail {
    order: ErpPurchaseOrder;
    items: ErpPurchaseItem[];
}

export interface ErpSalesOrder {
    id?: number;
    orderNo?: string;
    customerName: string;
    warehouseId: number;
    status?: string;
    totalAmount?: number;
    remark?: string;
    owner?: string;
    shippedTime?: string;
    createTime?: string;
    updateTime?: string;
}

export interface ErpSalesItem {
    id?: number;
    orderId?: number;
    materialId: number;
    quantity: number;
    unitPrice?: number;
    amount?: number;
}

export interface ErpSalesOrderDetail {
    order: ErpSalesOrder;
    items: ErpSalesItem[];
}

export interface StockChangePayload {
    warehouseId: number;
    materialId: number;
    quantity: number;
    refType?: string;
    refId?: number;
    remark?: string;
    operator?: string;
}

export const materialApi = {
    list: (params?: { keyword?: string; category?: string; status?: string }) =>
        request.get('/erp/material/list', { params }),
    get: (id: number) => request.get('/erp/material/get', { params: { id } }),
    add: (data: ErpMaterial) => request.post('/erp/material/add', data),
    update: (id: number, data: Partial<ErpMaterial>) =>
        request.post('/erp/material/update', data, { params: { id } }),
    remove: (id: number) => request.post('/erp/material/delete', null, { params: { id } }),
};

export const supplierApi = {
    list: (params?: { keyword?: string; status?: string }) =>
        request.get('/erp/supplier/list', { params }),
    get: (id: number) => request.get('/erp/supplier/get', { params: { id } }),
    add: (data: ErpSupplier) => request.post('/erp/supplier/add', data),
    update: (id: number, data: Partial<ErpSupplier>) =>
        request.post('/erp/supplier/update', data, { params: { id } }),
    remove: (id: number) => request.post('/erp/supplier/delete', null, { params: { id } }),
};

export const warehouseApi = {
    list: (params?: { keyword?: string; status?: string }) =>
        request.get('/erp/warehouse/list', { params }),
    get: (id: number) => request.get('/erp/warehouse/get', { params: { id } }),
    add: (data: ErpWarehouse) => request.post('/erp/warehouse/add', data),
    update: (id: number, data: Partial<ErpWarehouse>) =>
        request.post('/erp/warehouse/update', data, { params: { id } }),
    remove: (id: number) => request.post('/erp/warehouse/delete', null, { params: { id } }),
};

export const inventoryApi = {
    list: (params?: { warehouseId?: number; materialId?: number; keyword?: string }) =>
        request.get('/erp/inventory/list', { params }),
    get: (warehouseId: number, materialId: number) =>
        request.get('/erp/inventory/get', { params: { warehouseId, materialId } }),
    stockIn: (data: StockChangePayload) => request.post('/erp/inventory/stock-in', data),
    stockOut: (data: StockChangePayload) => request.post('/erp/inventory/stock-out', data),
    records: (params?: { warehouseId?: number; materialId?: number; recordType?: string }) =>
        request.get('/erp/inventory/records', { params }),
};

export const purchaseApi = {
    list: (params?: { keyword?: string; supplierId?: number; status?: string }) =>
        request.get('/erp/purchase/list', { params }),
    get: (id: number) => request.get('/erp/purchase/get', { params: { id } }),
    add: (data: { order: Partial<ErpPurchaseOrder>; items: ErpOrderItemCommand[] }) =>
        request.post('/erp/purchase/add', data),
    receive: (id: number, operator?: string) =>
        request.post('/erp/purchase/receive', null, { params: { id, operator } }),
    cancel: (id: number) => request.post('/erp/purchase/cancel', null, { params: { id } }),
    remove: (id: number) => request.post('/erp/purchase/delete', null, { params: { id } }),
};

export const salesApi = {
    list: (params?: { keyword?: string; customerName?: string; status?: string }) =>
        request.get('/erp/sales/list', { params }),
    get: (id: number) => request.get('/erp/sales/get', { params: { id } }),
    add: (data: { order: Partial<ErpSalesOrder>; items: ErpOrderItemCommand[] }) =>
        request.post('/erp/sales/add', data),
    ship: (id: number, operator?: string) =>
        request.post('/erp/sales/ship', null, { params: { id, operator } }),
    cancel: (id: number) => request.post('/erp/sales/cancel', null, { params: { id } }),
    remove: (id: number) => request.post('/erp/sales/delete', null, { params: { id } }),
};

export const dashboardApi = {
    stats: () => request.get('/erp/dashboard/stats'),
};

export default request;
