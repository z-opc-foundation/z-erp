import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { ConfigProvider } from 'antd'
import zhCN from 'antd/locale/zh_CN'
import { antdTheme } from '@yuku123/z-frontend-common/ui'
import 'antd/dist/reset.css'
import '@yuku123/z-frontend-common/blocks.css'
import App from './App'

// suit 只做壳：默认 apiBase='/api'（本 dev 经 vite proxy 转 z-erp-admin:8085）。
createRoot(document.getElementById('root')!).render(
    <StrictMode>
        <ConfigProvider locale={zhCN} theme={antdTheme}>
            <App />
        </ConfigProvider>
    </StrictMode>,
)
