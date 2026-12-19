import React, { useEffect, useState } from 'react';
import {
    Button, Card, Form, Input, InputNumber, message, Modal, Popconfirm, Select, Space, Table, Tag,
} from 'antd';
import { MinusCircleOutlined, PlusOutlined, ReloadOutlined, SwapRightOutlined } from '@ant-design/icons';
import { EmptyState } from '@yuku123/z-frontend-common/ui';
import { materialApi, stockTransferApi, warehouseApi } from '../services/api';

export const TRANSFER_STATUS: Record<string, { label: string; color: string }> = {
    DRAFT: { label: '草稿', color: 'default' },
    DONE: { label: '已调拨', color: 'success' },
    CANCELLED: { label: '已取消', color: 'warning' },
};

/** 库存调拨：路径 /z-erp/transfer（源仓 -> 目标仓，出源仓 + 入目标仓） */
const StockTransferList: React.FC = () => {
    const [rows, setRows] = useState<any[]>([]);
    const [loading, setLoading] = useState(false);
    const [modalOpen, setModalOpen] = useState(false);
    const [detailOpen, setDetailOpen] = useState(false);
    const [detail, setDetail] = useState<any>(null);
    const [filters, setFilters] = useState<{ keyword?: string; fromWarehouseId?: number; toWarehouseId?: number; status?: string }>({});
    const [materials, setMaterials] = useState<any[]>([]);
    const [warehouses, setWarehouses] = useState<any[]>([]);
    const [form] = Form.useForm();

    const loadMasters = async () => {
        try {
            const [ms, ws] = await Promise.all([materialApi.list(), warehouseApi.list()]);
            setMaterials(Array.isArray(ms) ? ms : []);
            setWarehouses(Array.isArray(ws) ? ws : []);
        } catch {
            /* 忽略 */
        }
    };

    const load = async () => {
        setLoading(true);
        try {
            const data = await stockTransferApi.list({
                keyword: filters.keyword || undefined,
                fromWarehouseId: filters.fromWarehouseId || undefined,
                toWarehouseId: filters.toWarehouseId || undefined,
                status: filters.status || undefined,
            });
            setRows(Array.isArray(data) ? data : []);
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
    }, [filters]);

    const warehouseName = (id: number) => warehouses.find((x) => x.id === id)?.name || `#${id}`;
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
            await stockTransferApi.add({
                transfer: {
                    fromWarehouseId: v.fromWarehouseId,
                    toWarehouseId: v.toWarehouseId,
                    owner: v.owner,
                    remark: v.remark,
                },
                items: (v.items || []).map((it: any) => ({
                    materialId: it.materialId,
                    quantity: it.quantity,
                })),
            });
            message.success('调拨单已创建');
            setModalOpen(false);
            load();
        } catch (e: any) {
            if (e?.errorFields) return;
            message.error('保存失败: ' + (e?.message || e));
        }
    };

    const handleComplete = async (id: number) => {
        try {
            await stockTransferApi.complete(id);
            message.success('调拨完成');
            load();
        } catch (e: any) {
            message.error('调拨失败: ' + (e?.message || e));
        }
    };

    const handleCancel = async (id: number) => {
        try {
            await stockTransferApi.cancel(id);
            message.success('已取消');
            load();
        } catch (e: any) {
            message.error('取消失败: ' + (e?.message || e));
        }
    };

    const handleDelete = async (id: number) => {
        try {
            await stockTransferApi.remove(id);
            message.success('删除成功');
            load();
        } catch (e: any) {
            message.error('删除失败: ' + (e?.message || e));
        }
    };

    const openDetail = async (id: number) => {
        try {
            const d = await stockTransferApi.get(id);
            setDetail(d);
            setDetailOpen(true);
        } catch (e: any) {
            message.error('加载详情失败: ' + (e?.message || e));
        }
    };

    return (
        <div>
            <Card
                title={<Space><SwapRightOutlined /> 库存调拨</Space>}
                extra={
                    <Space wrap>
                        <Input.Search allowClear placeholder="搜单号 / 备注 / 经办人" style={{ width: 190 }}
                                      onSearch={(v) => setFilters((f) => ({ ...f, keyword: v }))} />
                        <Select allowClear placeholder="源仓库" style={{ width: 130 }}
                                options={warehouses.map((w) => ({ value: w.id, label: w.name }))}
                                onChange={(v) => setFilters((f) => ({ ...f, fromWarehouseId: v }))} />
                        <Select allowClear placeholder="目标仓库" style={{ width: 130 }}
                                options={warehouses.map((w) => ({ value: w.id, label: w.name }))}
                                onChange={(v) => setFilters((f) => ({ ...f, toWarehouseId: v }))} />
                        <Select allowClear placeholder="状态" style={{ width: 100 }}
                                options={Object.entries(TRANSFER_STATUS).map(([value, v]) => ({ value, label: v.label }))}
                                onChange={(v) => setFilters((f) => ({ ...f, status: v }))} />
                        <Button icon={<ReloadOutlined />} onClick={load}>刷新</Button>
                        <Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>新建调拨单</Button>
                    </Space>
                }
            >
                <Table
                    rowKey="id"
                    dataSource={rows}
                    loading={loading}
                    pagination={{ pageSize: 20, showSizeChanger: true, showTotal: (t) => `共 ${t} 条` }}
                    locale={{ emptyText: <EmptyState title="还没有调拨单" description="点击右上角「新建调拨单」在仓库间调拨库存" /> }}
                    columns={[
                        { title: 'ID', dataIndex: 'id', width: 60 },
                        { title: '调拨单号', dataIndex: 'transferNo', width: 200 },
                        { title: '源仓库', dataIndex: 'fromWarehouseId', width: 140, render: (id) => warehouseName(id) },
                        { title: '目标仓库', dataIndex: 'toWarehouseId', width: 140, render: (id) => warehouseName(id) },
                        {
                            title: '状态', dataIndex: 'status', width: 90,
                            render: (s) => {
                                const cfg = TRANSFER_STATUS[s];
                                return cfg ? <Tag color={cfg.color}>{cfg.label}</Tag> : (s || '-');
                            },
                        },
                        { title: '经办人', dataIndex: 'owner', width: 90, render: (t) => t || '-' },
                        { title: '完成时间', dataIndex: 'transferredTime', width: 170, render: (t) => t || '-' },
                        {
                            title: '操作', width: 240, fixed: 'right',
                            render: (_, r) => (
                                <Space size={0}>
                                    <Button type="link" size="small" onClick={() => openDetail(r.id)}>详情</Button>
                                    {r.status === 'DRAFT' && (
                                        <>
                                            <Popconfirm title="确认完成调拨？" description="将从源仓出库并入库目标仓，写入两条 TRANSFER 流水。"
                                                        okText="完成调拨" cancelText="取消"
                                                        onConfirm={() => handleComplete(r.id)}>
                                                <Button type="link" size="small">完成调拨</Button>
                                            </Popconfirm>
                                            <Popconfirm title="确认取消该调拨单？" okText="取消单" cancelText="返回"
                                                        onConfirm={() => handleCancel(r.id)}>
                                                <Button type="link" size="small">取消</Button>
                                            </Popconfirm>
                                            <Popconfirm title="确认删除该调拨单？" okText="删除" okButtonProps={{ danger: true }}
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
            </Card>

            <Modal title="新建调拨单" open={modalOpen} onCancel={() => setModalOpen(false)}
                   onOk={handleSave} destroyOnHidden width={760}>
                <Form form={form} layout="vertical">
                    <Space style={{ width: '100%' }} size={12}>
                        <Form.Item name="fromWarehouseId" label="源仓库" rules={[{ required: true, message: '请选择源仓库' }]}>
                            <Select style={{ width: 200 }} placeholder="选择源仓库"
                                    options={warehouses.map((w) => ({ value: w.id, label: w.name }))} />
                        </Form.Item>
                        <Form.Item name="toWarehouseId" label="目标仓库" rules={[{ required: true, message: '请选择目标仓库' }]}>
                            <Select style={{ width: 200 }} placeholder="选择目标仓库"
                                    options={warehouses.map((w) => ({ value: w.id, label: w.name }))} />
                        </Form.Item>
                        <Form.Item name="owner" label="经办人">
                            <Input placeholder="经办人" style={{ width: 140 }} />
                        </Form.Item>
                    </Space>
                    <Form.Item name="remark" label="备注">
                        <Input placeholder="调拨原因 / 说明" />
                    </Form.Item>
                    <Form.List name="items">
                        {(fields, { add, remove }) => (
                            <>
                                {fields.map((field) => (
                                    <Space key={field.key} align="baseline" style={{ width: '100%' }}>
                                        <Form.Item name={[field.name, 'materialId']} rules={[{ required: true, message: '请选择物料' }]}>
                                            <Select showSearch optionFilterProp="label" style={{ width: 280 }} placeholder="物料"
                                                    options={materials.map((m) => ({ value: m.id, label: `${m.code} ${m.name}` }))} />
                                        </Form.Item>
                                        <Form.Item name={[field.name, 'quantity']} rules={[{ required: true, message: '数量' }]}>
                                            <InputNumber min={0.01} precision={2} placeholder="数量" style={{ width: 120 }} />
                                        </Form.Item>
                                        <Button type="text" danger icon={<MinusCircleOutlined />} onClick={() => remove(field.name)} />
                                    </Space>
                                ))}
                                <Button type="dashed" block icon={<PlusOutlined />} onClick={() => add({ quantity: 1 })}>
                                    添加明细行
                                </Button>
                            </>
                        )}
                    </Form.List>
                </Form>
            </Modal>

            <Modal title="调拨单详情" open={detailOpen} onCancel={() => setDetailOpen(false)}
                   footer={null} destroyOnHidden width={680}>
                {detail && (
                    <>
                        <div style={{ marginBottom: 12 }}>
                            单号：<b>{detail.transfer?.transferNo}</b> ·
                            源仓库：{warehouseName(detail.transfer?.fromWarehouseId)} →
                            目标仓库：{warehouseName(detail.transfer?.toWarehouseId)} ·
                            状态：{TRANSFER_STATUS[detail.transfer?.status]?.label || detail.transfer?.status}
                        </div>
                        <Table
                            size="small"
                            rowKey="id"
                            pagination={false}
                            dataSource={detail.items || []}
                            columns={[
                                { title: '物料', dataIndex: 'materialId', render: (id) => materialLabel(id) },
                                { title: '数量', dataIndex: 'quantity', width: 120, render: (v) => Number(v) },
                            ]}
                        />
                    </>
                )}
            </Modal>
        </div>
    );
};

export default StockTransferList;
