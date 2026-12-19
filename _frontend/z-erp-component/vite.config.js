import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import dts from 'vite-plugin-dts';
import path from 'path';
import { safeEmptyOutDir } from '../../build-tools/safe-vite-plugin.mjs';

// z-erp 组件层 — Vite library mode 三入口：
//   .      → dist/index.js  （ERPApp + services 桶导出）
//   ./pages → dist/pages.js （routes manifest + configureCrm，宿主重组契约面）
//   ./menu  → dist/menu.js  （零依赖菜单清单，宿主侧栏引用不拖入页面代码）
export default defineConfig({
    plugins: [
        safeEmptyOutDir(),
        react(),
        dts({ tsconfigPath: path.resolve(__dirname, 'tsconfig.json'), rollupTypes: true }),
    ],
    build: {
        lib: {
            entry: {
                index: path.resolve(__dirname, 'src/index.ts'),
                pages: path.resolve(__dirname, 'src/pages.tsx'),
                menu: path.resolve(__dirname, 'src/menu.ts'),
            },
            formats: ['es'],
        },
        outDir: 'dist',
        emptyOutDir: false,
        sourcemap: false,
        rollupOptions: {
            external: (id) =>
                id === 'react' || id === 'react-dom' || id.startsWith('react-dom/')
                || id === 'react-router-dom' || id === 'antd' || id.startsWith('antd/')
                || id === '@ant-design/icons' || id.startsWith('@ant-design/icons/')
                || id === 'axios' || id === '@yuku123/z-frontend-common'
                || id.startsWith('@yuku123/z-frontend-common/'),
        },
    },
});
