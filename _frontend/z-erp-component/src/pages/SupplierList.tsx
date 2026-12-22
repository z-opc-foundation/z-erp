import React, { useEffect, useState } from 'react';
import { Button, Card, Form, Input, message, Modal, Popconfirm, Select, Space, Table, Tag } from 'antd';
import { DEFAULT_PAGINATION, EmptyState, ErrorState, LoadingState } from '@yuku123/z-frontend-common/ui';
import { PlusOutlined, ReloadOutlined, ShopOutlined } from '@ant-design/icons';
import { CrudModal, errText } from '../spec';
import { supplierApi } from '../services/api';

export const SUPPLIER_STATUS: Record<string, { label: string; color: string }> = {
    ENABLED: { label: '启用', color: 'success' },
    DISABLED: { label: '停用', color: 'default' },
};

/** 供应商管理：路径 /z-erp/suppliers */
const SupplierList: React.FC = () => {
    const [rows, setRows] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [modalOpen, setModalOpen] = useState(false);
    const [editing, setEditing] = useState<any>(null);
    const [filters, setFilters] = useState<{ keyword?: string; status?: string }>({});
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
            const data = await supplierApi.list({
                keyword: filters.keyword || undefined,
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
        form.setFieldsValue({ status: 'ENABLED' });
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
                await supplierApi.update(editing.id, v);
                message.success('更新成功');
            } else {
                await supplierApi.add(v);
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
            await supplierApi.remove(id);
            message.success('删除成功');
            load();
        } catch (e: any) {
            Modal.error({ title: '删除失败', content: errText(e) });
        }
    };

    return (
        <div>
            <Card
                title={<Space><ShopOutlined /> 供应商管理</Space>}
                extra={
                    <Space wrap>
                        <Input.Search
                            allowClear
                            placeholder="搜编码 / 名称 / 联系人"
                            style={{ width: 220 }}
                            onSearch={(v) => setFilters((f) => ({ ...f, keyword: v }))}
                        />
                        <Select key={filterEpoch}
                            allowClear
                            placeholder="状态"
                            style={{ width: 110 }}
                            options={Object.entries(SUPPLIER_STATUS).map(([value, v]) => ({ value, label: v.label }))}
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
                            title="还没有供应商"
                            description="点击右上角「新增供应商」开始建档"
                            actionText="新增供应商"
                            onAction={handleAdd}
                        />
                    ),
                    }}
                    columns={[
                        { title: 'ID', dataIndex: 'id', width: 60 },
                        { title: '编码', dataIndex: 'code', width: 120 },
                        { title: '供应商名称', dataIndex: 'name', width: 180 },
                        { title: '联系人', dataIndex: 'contactName', width: 100, render: (t) => t || '—' },
                        { title: '电话', dataIndex: 'phone', width: 140, render: (t) => t || '—' },
                        { title: '邮箱', dataIndex: 'email', width: 180, ellipsis: true, render: (t) => t || '—' },
                        { title: '地址', dataIndex: 'address', ellipsis: true, render: (t) => t || '—' },
                        {
                            title: '状态', dataIndex: 'status', width: 80,
                            render: (s) => {
                                const cfg = SUPPLIER_STATUS[s];
                                return cfg ? <Tag color={cfg.color}>{cfg.label}</Tag> : (s || '—');
                            },
                        },
                        {
                            title: '操作', width: 130, fixed: 'right',
                            render: (_, r) => (
                                <Space>
                                    <Button type="link" size="small" onClick={() => handleEdit(r)}>编辑</Button>
                                    <Popconfirm
                                        title={`删除供应商「${r.name}」？`}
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

            <CrudModal form={form} title={editing ? '编辑供应商' : '新增供应商'} open={modalOpen} onClose={() => setModalOpen(false)} onOk={handleSave} width={560}>
                <Form form={form} layout="vertical">
                    <Space style={{ width: '100%' }} size={12}>
                        <Form.Item name="code" label="供应商编码" rules={[{ required: true, message: '请输入供应商编码' }]}>
                            <Input placeholder="如: S-001" />
                        </Form.Item>
                        <Form.Item name="name" label="供应商名称" rules={[{ required: true, message: '请输入供应商名称' }]}>
                            <Input placeholder="如: 某某贸易有限公司" style={{ width: 280 }} />
                        </Form.Item>
                    </Space>
                    <Space style={{ width: '100%' }} size={12}>
                        <Form.Item name="contactName" label="联系人">
                            <Input placeholder="联系人" />
                        </Form.Item>
                        <Form.Item name="phone" label="电话">
                            <Input placeholder="联系电话" />
                        </Form.Item>
                        <Form.Item name="email" label="邮箱">
                            <Input placeholder="邮箱" />
                        </Form.Item>
                    </Space>
                    <Form.Item name="address" label="地址">
                        <Input placeholder="联系地址" />
                    </Form.Item>
                    <Form.Item name="status" label="状态">
                        <Select style={{ width: 130 }}
                                options={Object.entries(SUPPLIER_STATUS).map(([value, v]) => ({ value, label: v.label }))} />
                    </Form.Item>
                    <Form.Item name="remark" label="备注">
                        <Input.TextArea rows={2} />
                    </Form.Item>
                </Form>
            </CrudModal>
        </div>
    );
};

export default SupplierList;
