import React, { useEffect, useState } from 'react';
import { Button, Card, Form, Input, InputNumber, message, Modal, Select, Space, Table, Tabs, Tag } from 'antd';
import { DEFAULT_PAGINATION, EmptyState } from '@yuku123/z-frontend-common/ui';
import { ReloadOutlined, SwapOutlined } from '@ant-design/icons';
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
    const [loading, setLoading] = useState(false);
    const [materials, setMaterials] = useState<any[]>([]);
    const [warehouses, setWarehouses] = useState<any[]>([]);
    const [filters, setFilters] = useState<{ warehouseId?: number; recordType?: string }>({});
    const [modalOpen, setModalOpen] = useState(false);
    const [modalMode, setModalMode] = useState<'in' | 'out'>('in');
    const [form] = Form.useForm();

    const loadMasters = async () => {
        try {
            const [ms, ws] = await Promise.all([materialApi.list(), warehouseApi.list()]);
            setMaterials(Array.isArray(ms) ? ms : []);
            setWarehouses(Array.isArray(ws) ? ws : []);
        } catch {
            /* 忽略：主数据加载失败不影响库存展示 */
        }
    };

    const load = async () => {
        setLoading(true);
        try {
            if (tab === 'stock') {
                const data = await inventoryApi.list({ warehouseId: filters.warehouseId });
                setRows(Array.isArray(data) ? data : []);
            } else {
                const data = await inventoryApi.records({
                    warehouseId: filters.warehouseId,
                    recordType: tab === 'records' ? filters.recordType : undefined,
                });
                setRecords(Array.isArray(data) ? data : []);
            }
        } catch (e: any) {
            message.error('加载失败: ' + (e?.message || e));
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
            setModalOpen(false);
            load();
        } catch (e: any) {
            if (e?.errorFields) return;
            message.error('操作失败: ' + (e?.message || e));
        }
    };

    return (
        <div>
            <Card
                title={<Space><SwapOutlined /> 库存管理</Space>}
                extra={
                    <Space wrap>
                        <Select
                            allowClear
                            placeholder="仓库"
                            style={{ width: 150 }}
                            options={warehouses.map((w) => ({ value: w.id, label: w.name }))}
                            onChange={(v) => setFilters((f) => ({ ...f, warehouseId: v }))}
                        />
                        {tab === 'records' && (
                            <Select
                                allowClear
                                placeholder="流水类型"
                                style={{ width: 110 }}
                                options={[{ value: 'IN', label: '入库' }, { value: 'OUT', label: '出库' }]}
                                onChange={(v) => setFilters((f) => ({ ...f, recordType: v }))}
                            />
                        )}
                        <Button icon={<ReloadOutlined />} onClick={load}>刷新</Button>
                        <Button onClick={() => openChange('in')}>手工入库</Button>
                        <Button danger onClick={() => openChange('out')}>手工出库</Button>
                    </Space>
                }
            >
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
                                    dataSource={rows}
                                    loading={loading}
                                    pagination={{ ...DEFAULT_PAGINATION, pageSize: 20 }}
                                    locale={{ emptyText: <EmptyState title="暂无库存记录" description="采购收货或手工入库后这里会出现库存" /> }}
                                    columns={[
                                        { title: 'ID', dataIndex: 'id', width: 60 },
                                        { title: '仓库', dataIndex: 'warehouseId', width: 160, render: (id) => warehouseName(id) },
                                        { title: '物料', dataIndex: 'materialId', render: (id) => materialName(id) },
                                        { title: '数量', dataIndex: 'quantity', width: 120, render: (v) => Number(v).toFixed(2) },
                                        { title: '更新时间', dataIndex: 'updateTime', width: 170, render: (t) => t || '-' },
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
                                    dataSource={records}
                                    loading={loading}
                                    pagination={{ ...DEFAULT_PAGINATION, pageSize: 20 }}
                                    locale={{ emptyText: <EmptyState title="暂无库存流水" /> }}
                                    columns={[
                                        { title: 'ID', dataIndex: 'id', width: 60 },
                                        { title: '时间', dataIndex: 'createTime', width: 170, render: (t) => t || '-' },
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
                                            render: (t, r: any) => (t ? <Tag>{REF_LABEL[t] || t}{r.refId ? `#${r.refId}` : ''}</Tag> : '-'),
                                        },
                                        { title: '备注', dataIndex: 'remark', ellipsis: true, render: (t) => t || '-' },
                                        { title: '操作人', dataIndex: 'operator', width: 90, render: (t) => t || '-' },
                                    ]}
                                />
                            ),
                        },
                    ]}
                />
            </Card>

            <Modal title={modalMode === 'in' ? '手工入库' : '手工出库'} open={modalOpen}
                   onCancel={() => setModalOpen(false)} onOk={handleSave} destroyOnHidden width={520}>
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
            </Modal>
        </div>
    );
};

export default InventoryList;
