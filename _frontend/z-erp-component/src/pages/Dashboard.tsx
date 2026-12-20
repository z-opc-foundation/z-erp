import React, { useEffect, useState } from 'react';
import { Alert, Button, Card, Space, Statistic, Table, Tag } from 'antd';
import {
    AppstoreOutlined,
    ShopOutlined,
    ContainerOutlined,
    AlertOutlined,
    PlusOutlined,
    ReloadOutlined,
} from '@ant-design/icons';
import { EmptyState, ErrorState, LoadingState } from '@yuku123/z-frontend-common/ui';
import { useNavigate } from 'react-router-dom';
import { dashboardApi } from '../services/api';
import { useErpBase } from '../erpBase';
import { errText } from '../spec';

const PURCHASE_STATUS_LABEL: Record<string, string> = {
    DRAFT: '草稿',
    RECEIVED: '已收货',
    CANCELLED: '已取消',
};
const SALES_STATUS_LABEL: Record<string, string> = {
    DRAFT: '草稿',
    SHIPPED: '已发货',
    CANCELLED: '已取消',
};
const REF_LABEL: Record<string, string> = {
    PURCHASE: '采购',
    SALE: '销售',
    ADJUST: '手工',
    PURCHASE_RETURN: '采购退货',
    SALE_RETURN: '销售退货',
    TRANSFER: '调拨',
    STOCKTAKE: '盘点',
};

const num = (v: any) => Number(v) || 0;

type StatusBucket = { count?: number; amount?: number };

/** KPI 卡片网格：窄屏 auto-fill 自适应，不写死四列（spec §22.2）。 */
const GRID_STYLE: React.CSSProperties = {
    display: 'grid',
    gridTemplateColumns: 'repeat(auto-fill, minmax(240px, 1fr))',
    gap: 16,
    marginBottom: 16,
};

/** 卡片纵向堆叠容器：禁止左右 Col 分栏（spec §22.2）。 */
const STACK_STYLE: React.CSSProperties = {
    display: 'flex',
    flexDirection: 'column',
    gap: 16,
};

/** ERP 总览看板：路径 /z-erp/dashboard */
const Dashboard: React.FC = () => {
    const navigate = useNavigate();
    const base = useErpBase();
    const [stats, setStats] = useState<any>(null);
    const [loading, setLoading] = useState(true);
    const [loadError, setLoadError] = useState<string | null>(null);

    const load = async () => {
        setLoading(true);
        setLoadError(null);
        try {
            const data = await dashboardApi.stats();
            setStats(data || {});
        } catch (e: any) {
            setLoadError(errText(e));
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        load();
    }, []);

    if (loading && !stats) {
        return <LoadingState variant="cards" rows={4} />;
    }

    if (loadError && !stats) {
        return <ErrorState variant="full" title="总览加载失败" description={loadError} onRetry={load} />;
    }

    if (!stats) {
        return <LoadingState variant="cards" rows={4} />;
    }

    const purchaseByStatus: Record<string, StatusBucket> = stats.purchaseByStatus || {};
    const salesByStatus: Record<string, StatusBucket> = stats.salesByStatus || {};

    return (
        <div>
            {loadError && (
                <Alert
                    type="error"
                    showIcon
                    style={{ marginBottom: 16 }}
                    message="刷新总览失败，当前展示的是上次加载的数据"
                    description={loadError}
                    action={<Button size="small" onClick={load}>重试</Button>}
                />
            )}

            <div style={GRID_STYLE}>
                <Card>
                    <Statistic title="物料总数" value={num(stats.totalMaterials)} prefix={<AppstoreOutlined />} />
                </Card>
                <Card>
                    <Statistic title="供应商" value={num(stats.totalSuppliers)} prefix={<ShopOutlined />} />
                </Card>
                <Card>
                    <Statistic title="仓库" value={num(stats.totalWarehouses)} prefix={<ContainerOutlined />} />
                </Card>
                <Card>
                    <Statistic title="低库存预警" value={num(stats.lowStockCount)} prefix={<AlertOutlined />}
                               valueStyle={{ color: num(stats.lowStockCount) > 0 ? '#dc2626' : undefined }} />
                </Card>
                <Card>
                    <Statistic title="库存总量" value={num(stats.totalInventoryQuantity)} precision={2} />
                    <div style={{ marginTop: 8, color: '#64748b', fontSize: 12 }}>
                        库存记录 {num(stats.totalInventoryRecords)} 条 · 入库总量 {num(stats.totalStockInQuantity)} · 出库总量 {num(stats.totalStockOutQuantity)}
                    </div>
                </Card>
                <Card>
                    <Statistic title="采购总额（不含取消）" value={num(stats.totalPurchaseAmount)} precision={2} />
                    <div style={{ marginTop: 8, color: '#64748b', fontSize: 12 }}>
                        采购单共 {num(stats.totalPurchaseOrders)} 张
                    </div>
                </Card>
                <Card>
                    <Statistic title="销售总额（不含取消）" value={num(stats.totalSalesAmount)} precision={2} />
                    <div style={{ marginTop: 8, color: '#64748b', fontSize: 12 }}>
                        销售单共 {num(stats.totalSalesOrders)} 张
                    </div>
                </Card>
                <Card>
                    <Statistic title="采购退货（不含取消）" value={num(stats.totalPurchaseReturnAmount)} precision={2} />
                    <div style={{ marginTop: 8, color: '#64748b', fontSize: 12 }}>
                        退货单 {num(stats.totalPurchaseReturns)} 张
                    </div>
                </Card>
                <Card>
                    <Statistic title="销售退货（不含取消）" value={num(stats.totalSalesReturnAmount)} precision={2} />
                    <div style={{ marginTop: 8, color: '#64748b', fontSize: 12 }}>
                        退货单 {num(stats.totalSalesReturns)} 张
                    </div>
                </Card>
                <Card>
                    <Statistic title="库存调拨单" value={num(stats.totalStockTransfers)} />
                    <div style={{ marginTop: 8, color: '#64748b', fontSize: 12 }}>
                        已调拨 {num(stats.transferByStatus?.DONE?.count)} · 草稿 {num(stats.transferByStatus?.DRAFT?.count)}
                    </div>
                </Card>
                <Card>
                    <Statistic title="库存盘点单" value={num(stats.totalStocktakes)} />
                    <div style={{ marginTop: 8, color: '#64748b', fontSize: 12 }}>
                        已完成 {num(stats.stocktakeByStatus?.DONE?.count)} · 盘点中 {num(stats.stocktakeByStatus?.DRAFT?.count)}
                    </div>
                </Card>
            </div>

            <div style={STACK_STYLE}>
                <Card
                    title="低库存预警"
                    extra={
                        <Space>
                            <Button icon={<ReloadOutlined />} loading={loading} onClick={load}>刷新</Button>
                            <Button type="primary" icon={<PlusOutlined />}
                                    onClick={() => navigate(`${base}/purchase`)}>去采购</Button>
                        </Space>
                    }
                >
                    <Table
                        size="small"
                        rowKey="materialId"
                        scroll={{ x: 'max-content' }}
                        // 豁免 §2.2/§18.8：总览内嵌预警摘要，非完整列表页
                        pagination={false}
                        dataSource={stats.lowStockMaterials || []}
                        locale={{ emptyText: <EmptyState size="small" title="暂无低库存预警" /> }}
                        columns={[
                            { title: '编码', dataIndex: 'code', width: 90 },
                            { title: '物料', dataIndex: 'name', ellipsis: true },
                            { title: '当前', dataIndex: 'currentQuantity', width: 70, render: (v) => num(v) },
                            { title: '安全库存', dataIndex: 'safetyStock', width: 80, render: (v) => num(v) },
                        ]}
                    />
                </Card>

                <Card title="最近库存流水">
                    <Table
                        size="small"
                        rowKey="id"
                        scroll={{ x: 'max-content' }}
                        // 豁免 §2.2/§18.8：总览内嵌最近 10 条摘要，非完整列表页
                        pagination={false}
                        dataSource={stats.recentRecords || []}
                        locale={{ emptyText: <EmptyState size="small" title="还没有库存流水" /> }}
                        columns={[
                            { title: '时间', dataIndex: 'createTime', width: 160, render: (t) => t || '—' },
                            {
                                title: '类型', dataIndex: 'recordType', width: 80,
                                render: (t) => <Tag color={t === 'IN' ? 'green' : 'orange'}>{t === 'IN' ? '入库' : '出库'}</Tag>,
                            },
                            { title: '仓库', dataIndex: 'warehouseId', width: 70, render: (t) => `#${t}` },
                            { title: '物料', dataIndex: 'materialId', width: 70, render: (t) => `#${t}` },
                            { title: '数量', dataIndex: 'quantity', width: 80, render: (v) => num(v) },
                            { title: '结存', dataIndex: 'afterQty', width: 80, render: (v) => num(v) },
                            {
                                title: '来源', dataIndex: 'refType', width: 80,
                                render: (t) => (t ? <Tag>{REF_LABEL[t] || t}</Tag> : '—'),
                            },
                            { title: '操作人', dataIndex: 'operator', width: 90, render: (t) => t || '—' },
                        ]}
                    />
                </Card>

                <Card title="采购单状态分布">
                    <Table
                        size="small"
                        rowKey="key"
                        scroll={{ x: 'max-content' }}
                        // 豁免 §2.2/§18.8：状态分布表行数固定（≤3 行），不分页
                        pagination={false}
                        dataSource={Object.keys(PURCHASE_STATUS_LABEL).map((k) => ({
                            key: k,
                            label: PURCHASE_STATUS_LABEL[k],
                            count: purchaseByStatus[k]?.count ?? 0,
                            amount: purchaseByStatus[k]?.amount ?? 0,
                        }))}
                        columns={[
                            { title: '状态', dataIndex: 'label', render: (t) => <Tag>{t}</Tag> },
                            { title: '单数', dataIndex: 'count', render: (v) => num(v) },
                            { title: '金额', dataIndex: 'amount', render: (v) => num(v).toFixed(2) },
                        ]}
                    />
                </Card>

                <Card title="销售单状态分布">
                    <Table
                        size="small"
                        rowKey="key"
                        scroll={{ x: 'max-content' }}
                        // 豁免 §2.2/§18.8：状态分布表行数固定（≤3 行），不分页
                        pagination={false}
                        dataSource={Object.keys(SALES_STATUS_LABEL).map((k) => ({
                            key: k,
                            label: SALES_STATUS_LABEL[k],
                            count: salesByStatus[k]?.count ?? 0,
                            amount: salesByStatus[k]?.amount ?? 0,
                        }))}
                        columns={[
                            { title: '状态', dataIndex: 'label', render: (t) => <Tag>{t}</Tag> },
                            { title: '单数', dataIndex: 'count', render: (v) => num(v) },
                            { title: '金额', dataIndex: 'amount', render: (v) => num(v).toFixed(2) },
                        ]}
                    />
                </Card>
            </div>
        </div>
    );
};

export default Dashboard;
