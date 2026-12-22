import React, { useEffect, useState } from 'react';
import {
    Button, Card, Form, Input, InputNumber, message, Modal, Popconfirm, Select, Space, Table, Tag,
} from 'antd';
import { MinusCircleOutlined, PlusOutlined, ReloadOutlined, ShoppingCartOutlined } from '@ant-design/icons';
import { DEFAULT_PAGINATION, EmptyState, ErrorState, LoadingState } from '@yuku123/z-frontend-common/ui';
import { CrudModal, errText } from '../spec';
import { materialApi, purchaseApi, supplierApi, warehouseApi } from '../services/api';

export const PURCHASE_STATUS: Record<string, { label: string; color: string }> = {
    DRAFT: { label: '草稿', color: 'default' },
    RECEIVED: { label: '已收货', color: 'success' },
    CANCELLED: { label: '已取消', color: 'warning' },
};

/** 采购单：路径 /z-erp/purchase（下单 -> 收货入库 / 取消 / 删除草稿） */
const PurchaseList: React.FC = () => {
    const [rows, setRows] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [modalOpen, setModalOpen] = useState(false);
    const [detailOpen, setDetailOpen] = useState(false);
    const [detail, setDetail] = useState<any>(null);
    const [filters, setFilters] = useState<{ keyword?: string; supplierId?: number; status?: string }>({});
    const hasFilter = Object.values(filters).some((v) => v !== undefined && v !== null && v !== '');
    const [filterEpoch, setFilterEpoch] = useState(0);
    const clearFilters = () => {
        setFilters({});
        setFilterEpoch((n) => n + 1);
    };
    const [materials, setMaterials] = useState<any[]>([]);
    const [suppliers, setSuppliers] = useState<any[]>([]);
    const [warehouses, setWarehouses] = useState<any[]>([]);
    const [form] = Form.useForm();

    const loadMasters = async () => {
        try {
            const [ms, ss, ws] = await Promise.all([
                materialApi.list(), supplierApi.list(), warehouseApi.list(),
            ]);
            setMaterials(Array.isArray(ms) ? ms : []);
            setSuppliers(Array.isArray(ss) ? ss : []);
            setWarehouses(Array.isArray(ws) ? ws : []);
        } catch {
            message.warning('下拉主数据加载失败，名称可能显示为编号');
        }
    };

    const load = async () => {
        setLoading(true);
        try {
            const data = await purchaseApi.list({
                keyword: filters.keyword || undefined,
                supplierId: filters.supplierId || undefined,
                status: filters.status || undefined,
            });
            setRows(Array.isArray(data) ? data : []);
            setError(null);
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
    }, [filters]);

    const supplierName = (id: number) => {
        const s = suppliers.find((x) => x.id === id);
        return s ? s.name : `#${id}`;
    };
    const warehouseName = (id: number) => {
        const w = warehouses.find((x) => x.id === id);
        return w ? w.name : `#${id}`;
    };
    const materialLabel = (id: number) => {
        const m = materials.find((x) => x.id === id);
        return m ? `${m.code} ${m.name}` : `#${id}`;
    };

    const handleAdd = () => {
        form.resetFields();
        form.setFieldsValue({ items: [{ quantity: 1 }] });
        setModalOpen(true);
    };

    const handleSave = async () => {
        try {
            const v = await form.validateFields();
            await purchaseApi.add({
                order: {
                    supplierId: v.supplierId,
                    warehouseId: v.warehouseId,
                    owner: v.owner,
                    remark: v.remark,
                },
                items: (v.items || []).map((it: any) => ({
                    materialId: it.materialId,
                    quantity: it.quantity,
                    unitPrice: it.unitPrice,
                })),
            });
            message.success('采购单已创建');
            setModalOpen(false);
            load();
        } catch (e: any) {
            if (e?.errorFields) return;
            Modal.error({ title: '保存失败', content: errText(e) });
        }
    };

    const handleReceive = async (id: number) => {
        try {
            await purchaseApi.receive(id);
            message.success('收货入库成功');
            load();
        } catch (e: any) {
            Modal.error({ title: '收货失败', content: errText(e) });
        }
    };

    const handleCancel = async (id: number) => {
        try {
            await purchaseApi.cancel(id);
            message.success('已取消');
            load();
        } catch (e: any) {
            Modal.error({ title: '取消失败', content: errText(e) });
        }
    };

    const handleDelete = async (id: number) => {
        try {
            await purchaseApi.remove(id);
            message.success('删除成功');
            load();
        } catch (e: any) {
            Modal.error({ title: '删除失败', content: errText(e) });
        }
    };

    const openDetail = async (id: number) => {
        try {
            const d = await purchaseApi.get(id);
            setDetail(d);
            setDetailOpen(true);
        } catch (e: any) {
            Modal.error({ title: '加载详情失败', content: errText(e) });
        }
    };

    return (
        <div>
            <Card
                title={<Space><ShoppingCartOutlined /> 采购单</Space>}
                extra={
                    <Space wrap>
                        <Input.Search
                            allowClear
                            placeholder="搜单号 / 备注 / 经办人"
                            style={{ width: 200 }}
                            onSearch={(v) => setFilters((f) => ({ ...f, keyword: v }))}
                        />
                        <Select key={filterEpoch}
                            allowClear
                            placeholder="供应商"
                            style={{ width: 150 }}
                            options={suppliers.map((s) => ({ value: s.id, label: s.name }))}
                            onChange={(v) => setFilters((f) => ({ ...f, supplierId: v }))}
                        />
                        <Select key={filterEpoch}
                            allowClear
                            placeholder="状态"
                            style={{ width: 110 }}
                            options={Object.entries(PURCHASE_STATUS).map(([value, v]) => ({ value, label: v.label }))}
                            onChange={(v) => setFilters((f) => ({ ...f, status: v }))}
                        />
                        <Button icon={<ReloadOutlined />} loading={loading} onClick={load}>刷新</Button>
                        <Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>新建采购单</Button>
                    </Space>
                }
            >
                {error ? (
                    <ErrorState title="加载失败" description={error} onRetry={load} />
                ) : loading && rows.length === 0 ? (
                    <LoadingState variant="table" rows={6} />
                ) : (
                <Table
                    rowKey="id"
                    size="small"
                    scroll={{ x: 'max-content' }}
                    dataSource={rows}
                    loading={loading}
                    pagination={{ ...DEFAULT_PAGINATION, pageSize: 20, showSizeChanger: true}}
                    locale={{ emptyText: hasFilter ? (
                        <EmptyState
                            title="没有匹配的记录"
                            description="换个筛选条件试试，或清空过滤查看全部。"
                            actionText="清空过滤"
                            onAction={clearFilters}
                        />
                    ) : (
                        <EmptyState
                            title="还没有采购单"
                            description="点击右上角「新建采购单」开始下单"
                            actionText="新建采购单"
                            onAction={handleAdd}
                        />
                    ) }}
                    columns={[
                        { title: 'ID', dataIndex: 'id', width: 60 },
                        { title: '单号', dataIndex: 'orderNo', width: 200 },
                        { title: '供应商', dataIndex: 'supplierId', width: 160, render: (id) => supplierName(id) },
                        { title: '入库仓库', dataIndex: 'warehouseId', width: 130, render: (id) => warehouseName(id) },
                        { title: '总金额', dataIndex: 'totalAmount', width: 110, render: (v) => Number(v ?? 0).toFixed(2) },
                        {
                            title: '状态', dataIndex: 'status', width: 90,
                            render: (s) => {
                                const cfg = PURCHASE_STATUS[s];
                                return cfg ? <Tag color={cfg.color}>{cfg.label}</Tag> : (s || '—');
                            },
                        },
                        { title: '经办人', dataIndex: 'owner', width: 90, render: (t) => t || '—' },
                        { title: '收货时间', dataIndex: 'receivedTime', width: 170, render: (t) => t || '—' },
                        {
                            title: '操作', width: 250, fixed: 'right',
                            render: (_, r) => (
                                <Space size={0}>
                                    <Button type="link" size="small" onClick={() => openDetail(r.id)}>详情</Button>
                                    {r.status === 'DRAFT' && (
                                        <>
                                            <Popconfirm title={`采购单「${r.orderNo}」收货入库？`} description="将按明细增加库存并写入 IN 流水。"
                                                        okText="收货" cancelText="取消"
                                                        onConfirm={() => handleReceive(r.id)}>
                                                <Button type="link" size="small">收货</Button>
                                            </Popconfirm>
                                            <Popconfirm title={`取消采购单「${r.orderNo}」？`} description="取消后单据不可恢复，仅草稿可取消。" okText="取消单" cancelText="返回"
                                                        onConfirm={() => handleCancel(r.id)}>
                                                <Button type="link" size="small">取消</Button>
                                            </Popconfirm>
                                            <Popconfirm title={`删除采购单「${r.orderNo}」？`} description="删除后不可恢复。" okText="删除" okButtonProps={{ danger: true }}
                                                        cancelText="返回" onConfirm={() => handleDelete(r.id)}>
                                                <Button type="link" size="small" danger>删除</Button>
                                            </Popconfirm>
                                        </>
                                    )}
                                </Space>
                            ),
                        },
                    ]}
                />
                )}
            </Card>

            <CrudModal form={form} title="新建采购单" open={modalOpen} onClose={() => setModalOpen(false)} onOk={handleSave} width={760}>
                <Form form={form} layout="vertical">
                    <Space style={{ width: '100%' }} size={12}>
                        <Form.Item name="supplierId" label="供应商" rules={[{ required: true, message: '请选择供应商' }]}>
                            <Select style={{ width: 220 }} placeholder="选择供应商"
                                    options={suppliers.map((s) => ({ value: s.id, label: `${s.code} ${s.name}` }))} />
                        </Form.Item>
                        <Form.Item name="warehouseId" label="入库仓库" rules={[{ required: true, message: '请选择仓库' }]}>
                            <Select style={{ width: 200 }} placeholder="选择仓库"
                                    options={warehouses.map((w) => ({ value: w.id, label: w.name }))} />
                        </Form.Item>
                        <Form.Item name="owner" label="经办人">
                            <Input placeholder="经办人" style={{ width: 140 }} />
                        </Form.Item>
                    </Space>
                    <Form.Item name="remark" label="备注">
                        <Input placeholder="备注" />
                    </Form.Item>
                    <Form.List name="items">
                        {(fields, { add, remove }) => (
                            <>
                                {fields.map((field) => (
                                    <Space key={field.key} align="baseline" style={{ width: '100%' }}>
                                        <Form.Item
                                            name={[field.name, 'materialId']}
                                            rules={[{ required: true, message: '请选择物料' }]}
                                        >
                                            <Select showSearch optionFilterProp="label" style={{ width: 280 }}
                                                    placeholder="物料"
                                                    options={materials.map((m) => ({ value: m.id, label: `${m.code} ${m.name}` }))} />
                                        </Form.Item>
                                        <Form.Item
                                            name={[field.name, 'quantity']}
                                            rules={[{ required: true, message: '数量' }]}
                                        >
                                            <InputNumber min={0.01} precision={2} placeholder="数量" style={{ width: 110 }} />
                                        </Form.Item>
                                        <Form.Item name={[field.name, 'unitPrice']}>
                                            <InputNumber min={0} precision={2} placeholder="单价(可选)" style={{ width: 130 }} />
                                        </Form.Item>
                                        <Button type="text" danger icon={<MinusCircleOutlined />} onClick={() => remove(field.name)} />
                                    </Space>
                                ))}
                                <Button type="dashed" block icon={<PlusOutlined />}
                                        onClick={() => add({ quantity: 1 })}>
                                    添加明细行
                                </Button>
                            </>
                        )}
                    </Form.List>
                </Form>
            </CrudModal>

            <Modal title="采购单详情" open={detailOpen} onCancel={() => setDetailOpen(false)}
                   footer={null} destroyOnHidden width={720}>
                {detail && (
                    <>
                        <div style={{ marginBottom: 12 }}>
                            单号：<b>{detail.order?.orderNo}</b> · 供应商：{supplierName(detail.order?.supplierId)} ·
                            状态：{PURCHASE_STATUS[detail.order?.status]?.label || detail.order?.status} ·
                            总金额：{Number(detail.order?.totalAmount ?? 0).toFixed(2)}
                        </div>
                        <Table
                            size="small"
                            rowKey="id"
                            scroll={{ x: 'max-content' }}
                            // 豁免 §2.2/§18.8：弹窗内明细表，不分页
                            pagination={false}
                            dataSource={detail.items || []}
                            columns={[
                                { title: '物料', dataIndex: 'materialId', render: (id) => materialLabel(id) },
                                { title: '数量', dataIndex: 'quantity', width: 100, render: (v) => Number(v) },
                                { title: '单价', dataIndex: 'unitPrice', width: 110, render: (v) => Number(v ?? 0).toFixed(2) },
                                { title: '小计', dataIndex: 'amount', width: 120, render: (v) => Number(v ?? 0).toFixed(2) },
                            ]}
                        />
                    </>
                )}
            </Modal>
        </div>
    );
};

export default PurchaseList;
