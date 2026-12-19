import { useEffect, useState } from 'react'
import { BrowserRouter, Navigate, Route, Routes, useNavigate } from 'react-router-dom'
import { AppLayout, ErrorBoundary } from '@yuku123/z-frontend-common'
import { LOGIN_PATH, menuItems, routeTable } from './pages-manifest'
import LoginPage from './LoginPage'
import { Button, Result } from 'antd'
import { ShopOutlined } from '@ant-design/icons'
import { componentVersion } from '@yuku123/z-erp-component/pages'

function NotFound() {
    const navigate = useNavigate();
    return (
        <Result
            status="404"
            title="页面不存在"
            subTitle="路由表里没有这条路径。"
            extra={<Button type="primary" onClick={() => navigate(menuItems[0].key)}>去首页</Button>}
        />
    )
}

function LoginRoute() {
    return <LoginPage />
}

function ProtectedShell() {
    const [user, setUser] = useState<{ name?: string; role?: string } | null>(null)
    const [ready, setReady] = useState(false)

    useEffect(() => {
        if (!localStorage.getItem('token')) {
            window.location.replace(LOGIN_PATH)
            return
        }
        const raw = localStorage.getItem('userInfo')
        if (raw) { try { setUser(JSON.parse(raw)) } catch { setUser({ name: raw }) } }
        setReady(true)
    }, [])

    if (!ready) return null

    return (
        <AppLayout
            menuItems={menuItems}
            appTitle="z-erp 进销存"
            appShort="z-erp"
            appVersion={componentVersion}
            appIcon={{
                icon: <ShopOutlined />,
                color: '#0f766e',
                label: 'z-erp 进销存',
            }}
            appUser={user}
        />
    )
}

/** suit 一次整合：登录路由 + 鉴权壳 + URL 即状态。 */
export default function App() {
    return (
        <ErrorBoundary>
            <BrowserRouter>
                <Routes>
                    <Route path={LOGIN_PATH} element={<LoginRoute />} />
                    <Route element={<ProtectedShell />}>
                        <Route path="/" element={<Navigate to={menuItems[0].key} replace />} />
                        {routeTable.map((r) => (
                            <Route key={r.path} path={r.path} element={<r.Component />} />
                        ))}
                        <Route path="*" element={<NotFound />} />
                    </Route>
                </Routes>
            </BrowserRouter>
        </ErrorBoundary>
    )
}
