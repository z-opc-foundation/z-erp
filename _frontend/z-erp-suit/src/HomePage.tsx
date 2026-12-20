import { Card, Space, Tag } from 'antd'
import { useNavigate } from 'react-router-dom'
import { useEffect, useState } from 'react'
import { menuItems } from './pages-manifest'
import { componentVersion } from '@yuku123/z-erp-component/pages'

interface UserInfo { name?: string; role?: string }

/** 首页 —— 登录后着陆页：欢迎语 + 版本/统计 Tag + 快捷入口卡（spec §16，§13 菜单直开页无页内标题）。 */
export default function HomePage() {
    const navigate = useNavigate()
    const [user, setUser] = useState<UserInfo | null>(null)

    useEffect(() => {
        const raw = localStorage.getItem('userInfo')
        if (raw) { try { setUser(JSON.parse(raw) as UserInfo) } catch { setUser({ name: raw }) } }
    }, [])

    const cards = menuItems.filter((m) => !m.key.endsWith('/home') && !m.key.endsWith('/docs'))

    return (
        <div>
            <Card style={{ marginBottom: 16, background: 'linear-gradient(135deg, #0f766e 0%, #14b8a6 100%)', border: 'none' }}>
                <div style={{ display: 'flex', flexDirection: 'column', gap: 6, color: '#fff' }}>
                    <div style={{ fontSize: 22, fontWeight: 600, color: '#fff' }}>
                        欢迎{user?.name ? `，${user.name}` : ''}
                    </div>
                    <div style={{ fontSize: 13, color: 'rgba(255,255,255,0.85)' }}>
                        z-erp 进销存管理 · 物料 / 供应商 / 仓库 / 库存 / 采购 / 销售
                    </div>
                    <Space size={8} wrap style={{ marginTop: 6 }}>
                        <Tag style={{ background: 'rgba(255,255,255,0.2)', color: '#fff', border: 'none' }}>
                            版本 {componentVersion}
                        </Tag>
                        <Tag style={{ background: 'rgba(255,255,255,0.2)', color: '#fff', border: 'none' }}>
                            {cards.length} 个功能模块
                        </Tag>
                        {user?.role && (
                            <Tag style={{ background: 'rgba(255,255,255,0.2)', color: '#fff', border: 'none' }}>{user.role}</Tag>
                        )}
                    </Space>
                </div>
            </Card>

            <div style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fill, minmax(240px, 1fr))',
                gap: 16,
            }}>
                {cards.map((m) => (
                    <Card
                        key={m.key}
                        hoverable
                        role="button"
                        tabIndex={0}
                        onClick={() => navigate(m.key)}
                        onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); navigate(m.key) } }}
                        style={{ borderTop: '3px solid #0f766e' }}
                    >
                        <Space align="start" size={12}>
                            <div style={{
                                width: 44, height: 44, borderRadius: 8, flexShrink: 0,
                                background: 'rgba(15,118,110,0.08)', color: '#0f766e',
                                display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 20,
                            }}>
                                {m.icon}
                            </div>
                            <div style={{ minWidth: 0 }}>
                                <div style={{ fontSize: 15, fontWeight: 600, color: '#0f172a' }}>{m.label}</div>
                                {m.desc && (
                                    <div style={{ fontSize: 12, color: '#94a3b8', marginTop: 2 }}>{m.desc}</div>
                                )}
                            </div>
                        </Space>
                    </Card>
                ))}
            </div>
        </div>
    )
}
