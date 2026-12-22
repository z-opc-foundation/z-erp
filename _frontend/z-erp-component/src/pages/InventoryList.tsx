import React, { useEffect, useState } from 'react';
import { Button, Card, Form, Input, InputNumber, message, Modal, Select, Space, Table, Tabs, Tag } from 'antd';
import { DEFAULT_PAGINATION, EmptyState, ErrorState, LoadingState } from '@yuku123/z-frontend-common/ui';
import { ReloadOutlined, SwapOutlined } from '@ant-design/icons';
import { CrudModal, errText } from '../spec';
import { inventoryApi, materialApi, warehouseApi } from '../services/api';

const REF_LABEL: Record<string, string> = {
    PURCHASE: '采购',
    SALE: '销售',
    ADJUST: '手工',
    PURCHASE_RETURN: '采购退货',
    SALE_RETURN: '销售退货',
    TRANSFER: '调拨',
    STOCKTAKE: '盘点',
};

/** 库存管理：路径 /z-erp/inventory（库存查询 + 手工出入库 + 流水） */
const InventoryList: React.FC = () => {
    const [tab, setTab] = useState<'stock' | 'records'>('stock');
    const [rows, setRows] = useState<any[]>([]);
    const [records, setRecords] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [materials, setMaterials] = useState<any[]>([]);
    const [warehouses, setWarehouses] = useState<any[]>([]);
    const [filters, setFilters] = useState<{ warehouseId?: number; recordType?: string }>({});
    const [modalOpen, setModalOpen] = useState(false);
    const [modalMode, setModalMode] = useState<'in' | 'out'>('in');
    const [form] = Form.useForm();

    const hasFilter = Object.values(filters).some((v) => v !== undefined && v !== null && v !== '');
    const [filterEpoch, setFilterEpoch] = useState(0);
    const clearFilters = () => {
        setFilters({});
        setFilterEpoch((n) => n + 1);
    };

    const loadMasters = async () => {
        try {
            const [ms, ws] = await Promise.all([materialApi.list(), warehouseApi.list()]);
            setMaterials(Array.isArray(ms) ? ms : []);
            setWarehouses(Array.isArray(ws) ? ws : []);
        } catch {
            message.warning('主数据加载失败，名称可能显示为编号');
        }
    };

    const load = async () => {
        setLoading(true);
        try {
            if (tab === 'stock') {
                const data = await inventoryApi.list({ warehouseId: filters.warehouseId });
                setRows(Array.isArray(data) ? data : []);
                setError(null);
            } else {
                const data = await inventoryApi.records({
                    warehouseId: filters.warehouseId,
                    recordType: filters.recordType,
                });
                setRecords(Array.isArray(data) ? data : []);
                setError(null);
            }
        } catch (e: any) {
            setError(errText(e));
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadMasters();
    }, []);

    useEffect(() => {
        load();
    }, [tab, filters]);

    const materialName = (id: number) => {
        const m = materials.find((x) => x.id === id);
        return m ? `${m.code} ${m.name}` : `#${id}`;
    };
    const warehouseName = (id: number) => {
        const w = warehouses.find((x) => x.id === id);
        return w ? w.name : `#${id}`;
    };

    const openChange = (mode: 'in' | 'out') => {
        setModalMode(mode);
        form.resetFields();
        form.setFieldsValue({ quantity: 1, refType: 'ADJUST' });
        setModalOpen(true);
    };

    const handleSave = async () => {
        try {
            const v = await form.validateFields();
            if (modalMode === 'in') {
                await inventoryApi.stockIn(v);
                message.success('入库成功');
            } else {
                await inventoryApi.stockOut(v);
                message.success('出库成功');
            }
            form.resetFields();
            setModalOpen(false);
            load();
        } catch (e: any) {
            if (e?.errorFields) return;
            Modal.error({ title: modalMode === 'in' ? '入库失败' : '出库失败', content: errText(e) });
        }
    };

    const currentRows = tab === 'stock' ? rows : records;

    return (
        <div>
            <Card
                title={<Space><SwapOutlined /> 库存管理</Space>}
                extra={
                    <Space wrap>
                        <Select
                            key={filterEpoch}
                            allowClear
                            placeholder="仓库"
                            style={{ width: 150 }}
                            options={warehouses.map((w) => ({ value: w.id, label: w.name }))}
                            onChange={(v) => setFilters((f) => ({ ...f, warehouseId: v }))}
                        />
                        {tab === 'records' && (
                            <Select
                                key={filterEpoch}
                                allowClear
                                placeholder="流水类型"
                                style={{ width: 110 }}
                                options={[{ value: 'IN', label: '入库' }, { value: 'OUT', label: '出库' }]}
                                onChange={(v) => setFilters((f) => ({ ...f, recordType: v }))}
                            />
                        )}
                        <Button icon={<ReloadOutlined />} loading={loading} onClick={load}>刷新</Button>
                        <Button onClick={() => openChange('in')}>手工入库</Button>
                        <Button danger onClick={() => openChange('out')}>手工出库</Button>
                    </Space>
                }
            >
                {error ? (
                    <ErrorState title="加载失败" description={error} onRetry={load} />
                ) : loading && currentRows.length === 0 ? (
                    <LoadingState variant="table" rows={6} />
                ) : (
                    <Tabs
                        activeKey={tab}
                        onChange={(k) => setTab(k as 'stock' | 'records')}
                        items={[
                            {
                                key: 'stock',
                                label: '库存',
                                children: (
                                    <Table
                                        rowKey="id"
                                        size="small"
                                        scroll={{ x: 'max-content' }}
                                        dataSource={rows}
                                        loading={loading}
                                        pagination={{ ...DEFAULT_PAGINATION, pageSize: 20, showSizeChanger: true}}
                                        locale={{
                                            emptyText: hasFilter ? (
                                                <EmptyState
                                                    title="没有匹配的记录"
                                                    description="换个筛选条件试试，或清空过滤查看全部。"
                                                    actionText="清空过滤"
                                                    onAction={clearFilters}
                                                />
                                            ) : (
                                                <EmptyState
                                                    title="暂无库存记录"
                                                    description="采购收货或手工入库后这里会出现库存"
                                                    actionText="手工入库"
                                                    onAction={() => openChange('in')}
                                                />
                                            ),
                                        }}
                                        columns={[
                                            { title: 'ID', dataIndex: 'id', width: 60 },
                                            { title: '仓库', dataIndex: 'warehouseId', width: 160, render: (id) => warehouseName(id) },
                                            { title: '物料', dataIndex: 'materialId', render: (id) => materialName(id) },
                                            { title: '数量', dataIndex: 'quantity', width: 120, render: (v) => Number(v).toFixed(2) },
                                            { title: '更新时间', dataIndex: 'updateTime', width: 170, render: (t) => t || '—' },
                                        ]}
                                    />
                                ),
                            },
                            {
                                key: 'records',
                                label: '流水',
                                children: (
                                    <Table
                                        rowKey="id"
                                        size="small"
                                        scroll={{ x: 'max-content' }}
                                        dataSource={records}
                                        loading={loading}
                                        pagination={{ ...DEFAULT_PAGINATION, pageSize: 20, showSizeChanger: true}}
                                        locale={{
                                            emptyText: hasFilter ? (
                                                <EmptyState
                                                    title="没有匹配的记录"
                                                    description="换个筛选条件试试，或清空过滤查看全部。"
                                                    actionText="清空过滤"
                                                    onAction={clearFilters}
                                                />
                                            ) : (
                                                <EmptyState
                                                    title="暂无库存流水"
                                                    description="入库/出库/调拨/盘点等库存变动会记录在这里"
                                                    actionText="手工入库"
                                                    onAction={() => openChange('in')}
                                                />
                                            ),
                                        }}
                                        columns={[
                                            { title: 'ID', dataIndex: 'id', width: 60 },
                                            { title: '时间', dataIndex: 'createTime', width: 170, render: (t) => t || '—' },
                                            {
                                                title: '类型', dataIndex: 'recordType', width: 80,
                                                render: (t) => <Tag color={t === 'IN' ? 'green' : 'orange'}>{t === 'IN' ? '入库' : '出库'}</Tag>,
                                            },
                                            { title: '仓库', dataIndex: 'warehouseId', width: 130, render: (id) => warehouseName(id) },
                                            { title: '物料', dataIndex: 'materialId', width: 180, render: (id) => materialName(id) },
                                            { title: '数量', dataIndex: 'quantity', width: 90, render: (v) => Number(v) },
                                            { title: '变动前', dataIndex: 'beforeQty', width: 90, render: (v) => Number(v ?? 0) },
                                            { title: '变动后', dataIndex: 'afterQty', width: 90, render: (v) => Number(v ?? 0) },
                                            {
                                                title: '来源', dataIndex: 'refType', width: 90,
                                                render: (t, r: any) => (t ? <Tag>{REF_LABEL[t] || t}{r.refId ? `#${r.refId}` : ''}</Tag> : '—'),
                                            },
                                            { title: '备注', dataIndex: 'remark', ellipsis: true, render: (t) => t || '—' },
                                            { title: '操作人', dataIndex: 'operator', width: 90, render: (t) => t || '—' },
                                        ]}
                                    />
                                ),
                            },
                        ]}
                    />
                )}
            </Card>

            <CrudModal
                form={form}
                title={modalMode === 'in' ? '手工入库' : '手工出库'}
                open={modalOpen}
                onClose={() => setModalOpen(false)}
                onOk={handleSave}
                width={520}
            >
                <Form form={form} layout="vertical">
                    <Form.Item name="warehouseId" label="仓库" rules={[{ required: true, message: '请选择仓库' }]}>
                        <Select placeholder="选择仓库" options={warehouses.map((w) => ({ value: w.id, label: `${w.code} ${w.name}` }))} />
                    </Form.Item>
                    <Form.Item name="materialId" label="物料" rules={[{ required: true, message: '请选择物料' }]}>
                        <Select
                            showSearch
                            optionFilterProp="label"
                            placeholder="选择物料"
                            options={materials.map((m) => ({ value: m.id, label: `${m.code} ${m.name}` }))}
                        />
                    </Form.Item>
                    <Space style={{ width: '100%' }} size={12}>
                        <Form.Item name="quantity" label="数量" rules={[{ required: true, message: '请输入数量' }]}>
                            <InputNumber min={0.01} precision={2} style={{ width: 140 }} />
                        </Form.Item>
                        <Form.Item name="operator" label="操作人">
                            <Input placeholder="操作人" />
                        </Form.Item>
                    </Space>
                    <Form.Item name="remark" label="备注">
                        <Input.TextArea rows={2} placeholder="如: 盘点调整" />
                    </Form.Item>
                </Form>
            </CrudModal>
        </div>
    );
};

export default InventoryList;
