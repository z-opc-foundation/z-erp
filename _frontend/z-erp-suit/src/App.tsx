import { useEffect, useState } from 'react'
import { BrowserRouter, Navigate, Route, Routes, useNavigate } from 'react-router-dom'
import { AppLayout, ErrorBoundary, LoginPage } from '@yuku123/z-frontend-common'
import { EmptyState, LoadingState } from '@yuku123/z-frontend-common/ui'
import { LOGIN_PATH, menuItems, routeTable } from './pages-manifest'
import { componentVersion } from '@yuku123/z-erp-component/pages'

const ICON_URL = `${import.meta.env.BASE_URL}icon.png`

// lead 008 §16：CTC/SSO 接入前的 mock 登录；账号由构建期环境变量注入，不落源码。
const MOCK_AUTH = import.meta.env.VITE_MOCK_USER && import.meta.env.VITE_MOCK_PASSWORD
    ? {
        username: import.meta.env.VITE_MOCK_USER,
        password: import.meta.env.VITE_MOCK_PASSWORD,
        user: { name: import.meta.env.VITE_MOCK_USER, role: '管理员' },
    }
    : undefined

function NotFound() {
    const navigate = useNavigate();
    return (
        <EmptyState
            title="页面不存在"
            description="路由表里没有这条路径。回到首页开始。"
            actionText="去首页"
            onAction={() => navigate(menuItems[0].key)}
        />
    )
}

function LoginRoute() {
    return <LoginPage title="z-erp 进销存" mockAuth={MOCK_AUTH} redirectUrl={menuItems[0].key} />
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

    if (!ready) {
        return (
            <div style={{ padding: 48 }}>
                <LoadingState variant="cards" rows={2} />
            </div>
        )
    }

    return (
        <AppLayout
            menuItems={menuItems}
            appTitle="z-erp 进销存"
            appShort="z-erp"
            appVersion={componentVersion}
            appIcon={{
                icon: <img src={ICON_URL} alt="z-erp 进销存" style={{ width: '100%', height: '100%', objectFit: 'cover', borderRadius: 8 }} />,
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
