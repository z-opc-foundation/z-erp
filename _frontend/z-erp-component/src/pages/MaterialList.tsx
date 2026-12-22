import React, { useEffect, useState } from 'react';
import { Button, Card, Form, Input, InputNumber, message, Modal, Popconfirm, Select, Space, Table, Tag } from 'antd';
import { DEFAULT_PAGINATION, EmptyState, ErrorState, LoadingState } from '@yuku123/z-frontend-common/ui';
import { PlusOutlined, ReloadOutlined, AppstoreOutlined } from '@ant-design/icons';
import { CrudModal, errText } from '../spec';
import { materialApi } from '../services/api';

export const MATERIAL_STATUS: Record<string, { label: string; color: string }> = {
    ENABLED: { label: '启用', color: 'success' },
    DISABLED: { label: '停用', color: 'default' },
};

/** 物料管理：路径 /z-erp/materials */
const MaterialList: React.FC = () => {
    const [rows, setRows] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [modalOpen, setModalOpen] = useState(false);
    const [editing, setEditing] = useState<any>(null);
    const [filters, setFilters] = useState<{ keyword?: string; category?: string; status?: string }>({});
    const hasFilter = Object.values(filters).some((v) => v !== undefined && v !== null && v !== '');
    const [filterEpoch, setFilterEpoch] = useState(0);
    const clearFilters = () => {
        setFilters({});
        setFilterEpoch((n) => n + 1);
    };
    const [form] = Form.useForm();

    const load = async () => {
        setLoading(true);
        try {
            const data = await materialApi.list({
                keyword: filters.keyword || undefined,
                category: filters.category || undefined,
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
        load();
    }, [filters]);

    const handleAdd = () => {
        setEditing(null);
        form.resetFields();
        form.setFieldsValue({ status: 'ENABLED', unit: '件' });
        setModalOpen(true);
    };

    const handleEdit = (r: any) => {
        setEditing(r);
        form.resetFields();
        form.setFieldsValue(r);
        setModalOpen(true);
    };

    const handleSave = async () => {
        try {
            const v = await form.validateFields();
            if (editing) {
                await materialApi.update(editing.id, v);
                message.success('更新成功');
            } else {
                await materialApi.add(v);
                message.success('新增成功');
            }
            setModalOpen(false);
            load();
        } catch (e: any) {
            if (e?.errorFields) return;
            Modal.error({ title: '保存失败', content: errText(e) });
        }
    };

    const handleDelete = async (id: number) => {
        try {
            await materialApi.remove(id);
            message.success('删除成功');
            load();
        } catch (e: any) {
            Modal.error({ title: '删除失败', content: errText(e) });
        }
    };

    return (
        <div>
            <Card
                title={<Space><AppstoreOutlined /> 物料管理</Space>}
                extra={
                    <Space wrap>
                        <Input.Search
                            allowClear
                            placeholder="搜编码 / 名称 / 规格"
                            style={{ width: 220 }}
                            onSearch={(v) => setFilters((f) => ({ ...f, keyword: v }))}
                        />
                        <Input
                            allowClear
                            placeholder="分类"
                            style={{ width: 120 }}
                            onPressEnter={(e: any) => setFilters((f) => ({ ...f, category: e.target.value }))}
                        />
                        <Select key={filterEpoch}
                            allowClear
                            placeholder="状态"
                            style={{ width: 110 }}
                            options={Object.entries(MATERIAL_STATUS).map(([value, v]) => ({ value, label: v.label }))}
                            onChange={(v) => setFilters((f) => ({ ...f, status: v }))}
                        />
                        <Button icon={<ReloadOutlined />} loading={loading} onClick={load}>刷新</Button>
                        <Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>新增</Button>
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
                            title="还没有物料"
                            description="点击右上角「新增物料」开始建档"
                            actionText="新增物料"
                            onAction={handleAdd}
                        />
                    ),
                    }}
                    columns={[
                        { title: 'ID', dataIndex: 'id', width: 60 },
                        { title: '编码', dataIndex: 'code', width: 120 },
                        { title: '物料名称', dataIndex: 'name', width: 180 },
                        { title: '分类', dataIndex: 'category', width: 110, render: (t) => t || '—' },
                        { title: '规格', dataIndex: 'spec', width: 140, render: (t) => t || '—' },
                        { title: '单位', dataIndex: 'unit', width: 70, render: (t) => t || '—' },
                        {
                            title: '售价', dataIndex: 'price', width: 100,
                            render: (v) => (v != null ? Number(v).toFixed(2) : '—'),
                        },
                        {
                            title: '成本价', dataIndex: 'costPrice', width: 100,
                            render: (v) => (v != null ? Number(v).toFixed(2) : '—'),
                        },
                        {
                            title: '安全库存', dataIndex: 'safetyStock', width: 90,
                            render: (v) => (v != null ? Number(v) : '—'),
                        },
                        {
                            title: '状态', dataIndex: 'status', width: 80,
                            render: (s) => {
                                const cfg = MATERIAL_STATUS[s];
                                return cfg ? <Tag color={cfg.color}>{cfg.label}</Tag> : (s || '—');
                            },
                        },
                        {
                            title: '操作', width: 130, fixed: 'right',
                            render: (_, r) => (
                                <Space>
                                    <Button type="link" size="small" onClick={() => handleEdit(r)}>编辑</Button>
                                    <Popconfirm
                                        title={`删除物料「${r.name}」？`}
                                        description="删除后不可恢复。" okText="删除"
                                        okButtonProps={{ danger: true }}
                                        cancelText="取消"
                                        onConfirm={() => handleDelete(r.id)}
                                    >
                                        <Button type="link" size="small" danger>删除</Button>
                                    </Popconfirm>
                                </Space>
                            ),
                        },
                    ]}
                />
                )}
            </Card>

            <CrudModal form={form} title={editing ? '编辑物料' : '新增物料'} open={modalOpen} onClose={() => setModalOpen(false)} onOk={handleSave} width={600}>
                <Form form={form} layout="vertical">
                    <Space style={{ width: '100%' }} size={12}>
                        <Form.Item name="code" label="物料编码" rules={[{ required: true, message: '请输入物料编码' }]}>
                            <Input placeholder="如: M-001" />
                        </Form.Item>
                        <Form.Item name="name" label="物料名称" rules={[{ required: true, message: '请输入物料名称' }]}>
                            <Input placeholder="如: 电阻 10K" style={{ width: 260 }} />
                        </Form.Item>
                    </Space>
                    <Space style={{ width: '100%' }} size={12}>
                        <Form.Item name="category" label="分类">
                            <Input placeholder="如: 电子 / 五金" />
                        </Form.Item>
                        <Form.Item name="spec" label="规格型号">
                            <Input placeholder="规格" />
                        </Form.Item>
                        <Form.Item name="unit" label="单位">
                            <Input placeholder="件" style={{ width: 80 }} />
                        </Form.Item>
                    </Space>
                    <Space style={{ width: '100%' }} size={12}>
                        <Form.Item name="price" label="销售单价">
                            <InputNumber min={0} precision={2} style={{ width: 140 }} />
                        </Form.Item>
                        <Form.Item name="costPrice" label="成本单价">
                            <InputNumber min={0} precision={2} style={{ width: 140 }} />
                        </Form.Item>
                        <Form.Item name="safetyStock" label="安全库存">
                            <InputNumber min={0} style={{ width: 140 }} />
                        </Form.Item>
                        <Form.Item name="status" label="状态">
                            <Select style={{ width: 110 }}
                                    options={Object.entries(MATERIAL_STATUS).map(([value, v]) => ({ value, label: v.label }))} />
                        </Form.Item>
                    </Space>
                    <Form.Item name="remark" label="备注">
                        <Input.TextArea rows={2} />
                    </Form.Item>
                </Form>
            </CrudModal>
        </div>
    );
};

export default MaterialList;
