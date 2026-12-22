import React, { useEffect, useState } from 'react';
import {
    Button, Card, Form, Input, InputNumber, message, Modal, Popconfirm, Select, Space, Table, Tag,
} from 'antd';
import { PlusOutlined, ReloadOutlined, SafetyCertificateOutlined } from '@ant-design/icons';
import { DEFAULT_PAGINATION, EmptyState, ErrorState, LoadingState } from '@yuku123/z-frontend-common/ui';
import { CrudModal, errText } from '../spec';
import { materialApi, stocktakeApi, warehouseApi } from '../services/api';

export const STOCKTAKE_STATUS: Record<string, { label: string; color: string }> = {
    DRAFT: { label: '盘点中', color: 'default' },
    DONE: { label: '已完成', color: 'success' },
    CANCELLED: { label: '已取消', color: 'warning' },
};

/** 库存盘点：路径 /z-erp/stocktake（账面快照 -> 录入实盘 -> 差异调整：盘盈 IN / 盘亏 OUT） */
const StocktakeList: React.FC = () => {
    const [rows, setRows] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [modalOpen, setModalOpen] = useState(false);
    const [detailOpen, setDetailOpen] = useState(false);
    const [detail, setDetail] = useState<any>(null);
    const [detailId, setDetailId] = useState<number | null>(null);
    const [detailEditable, setDetailEditable] = useState(false);
    const [detailBusy, setDetailBusy] = useState(false);
    const [filters, setFilters] = useState<{ keyword?: string; warehouseId?: number; status?: string }>({});
    const hasFilter = Object.values(filters).some((v) => v !== undefined && v !== null && v !== '');
    const [filterEpoch, setFilterEpoch] = useState(0);
    const clearFilters = () => {
        setFilters({});
        setFilterEpoch((n) => n + 1);
    };
    const [materials, setMaterials] = useState<any[]>([]);
    const [warehouses, setWarehouses] = useState<any[]>([]);
    const [form] = Form.useForm();

    const loadMasters = async () => {
        try {
            const [ms, ws] = await Promise.all([materialApi.list(), warehouseApi.list()]);
            setMaterials(Array.isArray(ms) ? ms : []);
            setWarehouses(Array.isArray(ws) ? ws : []);
        } catch {
            message.warning('下拉主数据加载失败，名称可能显示为编号');
        }
    };

    const load = async () => {
        setLoading(true);
        try {
            const data = await stocktakeApi.list({
                keyword: filters.keyword || undefined,
                warehouseId: filters.warehouseId || undefined,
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

    const warehouseName = (id: number) => warehouses.find((x) => x.id === id)?.name || `#${id}`;
    const materialLabel = (id: number) => {
        const m = materials.find((x) => x.id === id);
        return m ? `${m.code} ${m.name}` : `#${id}`;
    };

    const handleAdd = () => {
        form.resetFields();
        setModalOpen(true);
    };

    const handleSave = async () => {
        try {
            const v = await form.validateFields();
            await stocktakeApi.add({
                stocktake: {
                    warehouseId: v.warehouseId,
                    owner: v.owner,
                    remark: v.remark,
                },
            });
            message.success('盘点单已创建（已按当前库存生成账面数）');
            setModalOpen(false);
            load();
        } catch (e: any) {
            if (e?.errorFields) return;
            Modal.error({ title: '保存失败', content: errText(e) });
        }
    };

    const openDetail = async (id: number) => {
        try {
            const d = await stocktakeApi.get(id);
            setDetail({
                stocktake: d.stocktake,
                items: (d.items || []).map((it: any) => ({ ...it, actualQty: Number(it.actualQty ?? 0) })),
            });
            setDetailId(id);
            setDetailEditable(d.stocktake?.status === 'DRAFT');
            setDetailOpen(true);
        } catch (e: any) {
            Modal.error({ title: '加载详情失败', content: errText(e) });
        }
    };

    const handleSaveItems = async () => {
        if (detailId == null || !detail) return;
        setDetailBusy(true);
        try {
            const items = (detail.items || []).map((it: any) => ({
                materialId: it.materialId,
                actualQty: Number(it.actualQty ?? 0),
            }));
            const d = await stocktakeApi.updateItems(detailId, items);
            setDetail({
                stocktake: d.stocktake,
                items: (d.items || []).map((it: any) => ({ ...it, actualQty: Number(it.actualQty ?? 0) })),
            });
            message.success('实盘数已保存');
        } catch (e: any) {
            Modal.error({ title: '保存失败', content: errText(e) });
        } finally {
            setDetailBusy(false);
        }
    };

    const handleComplete = async (id: number) => {
        setDetailBusy(true);
        try {
            await stocktakeApi.complete(id);
            message.success('盘点完成，库存已按差异调整');
            setDetailOpen(false);
            load();
        } catch (e: any) {
            Modal.error({ title: '盘点失败', content: errText(e) });
        } finally {
            setDetailBusy(false);
        }
    };

    const handleCancel = async (id: number) => {
        try {
            await stocktakeApi.cancel(id);
            message.success('已取消');
            load();
        } catch (e: any) {
            Modal.error({ title: '取消失败', content: errText(e) });
        }
    };

    const handleDelete = async (id: number) => {
        try {
            await stocktakeApi.remove(id);
            message.success('删除成功');
            load();
        } catch (e: any) {
            Modal.error({ title: '删除失败', content: errText(e) });
        }
    };

    const updateActual = (itemId: number, val: number | null) => {
        setDetail((prev: any) => {
            if (!prev) return prev;
            return {
                ...prev,
                items: (prev.items || []).map((it: any) =>
                    it.id === itemId
                        ? {
                            ...it,
                            actualQty: val ?? 0,
                            diffQty: Number(val ?? 0) - Number(it.bookQty ?? 0),
                        }
                        : it,
                ),
            };
        });
    };

    return (
        <div>
            <Card
                title={<Space><SafetyCertificateOutlined /> 库存盘点</Space>}
                extra={
                    <Space wrap>
                        <Input.Search key={filterEpoch} allowClear placeholder="搜单号 / 备注 / 经办人" style={{ width: 190 }}
                                      onSearch={(v) => setFilters((f) => ({ ...f, keyword: v }))} />
                        <Select key={filterEpoch} allowClear placeholder="仓库" style={{ width: 130 }}
                                options={warehouses.map((w) => ({ value: w.id, label: w.name }))}
                                onChange={(v) => setFilters((f) => ({ ...f, warehouseId: v }))} />
                        <Select key={filterEpoch} allowClear placeholder="状态" style={{ width: 100 }}
                                options={Object.entries(STOCKTAKE_STATUS).map(([value, v]) => ({ value, label: v.label }))}
                                onChange={(v) => setFilters((f) => ({ ...f, status: v }))} />
                        <Button icon={<ReloadOutlined />} loading={loading} onClick={load}>刷新</Button>
                        <Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>新建盘点单</Button>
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
                            title="还没有盘点单"
                            description="点击右上角「新建盘点单」按仓库生成账面快照并录入实盘"
                            actionText="新建盘点单"
                            onAction={handleAdd}
                        />
                    ) }}
                    columns={[
                        { title: 'ID', dataIndex: 'id', width: 60 },
                        { title: '盘点单号', dataIndex: 'stocktakeNo', width: 200 },
                        { title: '盘点仓库', dataIndex: 'warehouseId', width: 150, render: (id) => warehouseName(id) },
                        {
                            title: '状态', dataIndex: 'status', width: 90,
                            render: (s) => {
                                const cfg = STOCKTAKE_STATUS[s];
                                return cfg ? <Tag color={cfg.color}>{cfg.label}</Tag> : (s || '—');
                            },
                        },
                        { title: '经办人', dataIndex: 'owner', width: 90, render: (t) => t || '—' },
                        { title: '完成时间', dataIndex: 'doneTime', width: 170, render: (t) => t || '—' },
                        {
                            title: '操作', width: 240, fixed: 'right',
                            render: (_, r) => (
                                <Space size={0}>
                                    <Button type="link" size="small" onClick={() => openDetail(r.id)}>
                                        {r.status === 'DRAFT' ? '录入实盘' : '详情'}
                                    </Button>
                                    {r.status === 'DRAFT' && (
                                        <>
                                            <Popconfirm title={`取消盘点单「${r.stocktakeNo}」？`} description="取消后单据不可恢复，仅草稿可取消。" okText="取消单" cancelText="返回"
                                                        onConfirm={() => handleCancel(r.id)}>
                                                <Button type="link" size="small">取消</Button>
                                            </Popconfirm>
                                            <Popconfirm title={`删除盘点单「${r.stocktakeNo}」？`} description="删除后不可恢复。" okText="删除" okButtonProps={{ danger: true }}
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

            <CrudModal form={form} title="新建盘点单" open={modalOpen} onClose={() => setModalOpen(false)} onOk={handleSave} width={520}>
                <Form form={form} layout="vertical">
                    <Form.Item name="warehouseId" label="盘点仓库" rules={[{ required: true, message: '请选择仓库' }]}>
                        <Select placeholder="选择仓库（将按该仓库当前库存生成账面数）"
                                options={warehouses.map((w) => ({ value: w.id, label: w.name }))} />
                    </Form.Item>
                    <Form.Item name="owner" label="经办人">
                        <Input placeholder="经办人" />
                    </Form.Item>
                    <Form.Item name="remark" label="备注">
                        <Input placeholder="盘点说明" />
                    </Form.Item>
                </Form>
            </CrudModal>

            <Modal
                title={detailEditable ? '录入实盘数' : '盘点单详情'}
                open={detailOpen}
                maskClosable={false}
                onCancel={() => setDetailOpen(false)}
                footer={detailEditable ? (
                    <Space>
                        <Button onClick={() => setDetailOpen(false)}>关闭</Button>
                        <Button loading={detailBusy} onClick={handleSaveItems}>保存实盘</Button>
                        <Popconfirm title={`完成盘点单「${detail?.stocktake?.stocktakeNo || ''}」？`}
                                    description="将按实盘与账面差异做盘盈入库 / 盘亏出库，并写入 STOCKTAKE 流水。"
                                    okText="完成盘点" cancelText="取消" onConfirm={() => detailId != null && handleComplete(detailId)}>
                            <Button type="primary" loading={detailBusy}>完成盘点</Button>
                        </Popconfirm>
                    </Space>
                ) : null}
                destroyOnHidden
                width={720}
            >
                {detail && (
                    <>
                        <div style={{ marginBottom: 12 }}>
                            单号：<b>{detail.stocktake?.stocktakeNo}</b> ·
                            仓库：{warehouseName(detail.stocktake?.warehouseId)} ·
                            状态：{STOCKTAKE_STATUS[detail.stocktake?.status]?.label || detail.stocktake?.status}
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
                                { title: '账面数量', dataIndex: 'bookQty', width: 100, render: (v) => Number(v ?? 0) },
                                {
                                    title: '实盘数量', dataIndex: 'actualQty', width: 130,
                                    render: (v, r: any) => detailEditable ? (
                                        <InputNumber min={0} precision={2} value={Number(v ?? 0)} style={{ width: 100 }}
                                                     onChange={(val) => updateActual(r.id, val)} />
                                    ) : Number(v ?? 0),
                                },
                                {
                                    title: '差异', dataIndex: 'diffQty', width: 100,
                                    render: (v) => {
                                        const n = Number(v ?? 0);
                                        return (
                                            <Tag color={n > 0 ? 'success' : n < 0 ? 'error' : 'default'}>
                                                {n > 0 ? `+${n}` : n}
                                            </Tag>
                                        );
                                    },
                                },
                            ]}
                        />
                    </>
                )}
            </Modal>
        </div>
    );
};

export default StocktakeList;
