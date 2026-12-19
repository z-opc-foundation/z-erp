import React, { useEffect, useMemo, useRef, useState } from 'react';
import { ReadOutlined } from '@ant-design/icons';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import rehypeSlug from 'rehype-slug';
import { Prism as SyntaxHighlighter } from 'react-syntax-highlighter';
import { oneDark } from 'react-syntax-highlighter/dist/esm/styles/prism';
// @ts-ignore vite ?raw 编译期嵌入，不是 fetch
import docMarkdown from '../DOC.md?raw';

const TOC_WIDTH = 240;
const ACCENT = '#0f766e';
const ACCENT_BG = 'rgba(15,118,110,0.08)';

const slugify = (text: string) =>
    text.trim().toLowerCase().replace(/\s+/g, '-').replace(/[^一-龥\w\-]/g, '');

/** 组件文档页：渲染本目录 DOC.md，左侧 240px TOC + 右侧正文。 */
const ComponentDoc: React.FC = () => {
    const contentRef = useRef<HTMLElement>(null);
    const tocRef = useRef<HTMLElement>(null);
    const [activeId, setActiveId] = useState('');

    const headings = useMemo(() => {
        const acc: { level: number; text: string }[] = [];
        let inFence = false;
        for (const raw of String(docMarkdown).split('\n')) {
            const line = raw.trimEnd();
            if (/^```/.test(line)) {
                inFence = !inFence;
                continue;
            }
            if (inFence) continue;
            const m = /^(#{1,3})\s+(.+?)\s*$/.exec(line);
            if (m) acc.push({ level: m[1].length, text: m[2] });
        }
        return acc;
    }, []);

    const tocItems = useMemo(
        () => headings.filter((h) => h.level <= 2).map((h) => ({ level: h.level, id: slugify(h.text), text: h.text })),
        [headings],
    );

    useEffect(() => {
        const root = contentRef.current;
        if (!root) return;

        const list = () =>
            Array.from(root.querySelectorAll('h1, h2')).map((el) => ({
                id: el.id || slugify(el.textContent || ''),
                top: el.getBoundingClientRect().top,
            }));

        const computeActive = () => {
            const rootTop = root.getBoundingClientRect().top;
            const items = list();
            if (!items.length) return;
            let best = items[0].id;
            for (const n of items) {
                if (n.top - rootTop <= 80) best = n.id;
                else break;
            }
            setActiveId(best);
        };

        computeActive();
        const onScroll = () => computeActive();
        root.addEventListener('scroll', onScroll, { passive: true });
        window.addEventListener('scroll', onScroll, { passive: true, capture: true });
        window.addEventListener('resize', onScroll);
        const ro = new ResizeObserver(() => computeActive());
        ro.observe(root);
        return () => {
            root.removeEventListener('scroll', onScroll);
            window.removeEventListener('scroll', onScroll, true);
            window.removeEventListener('resize', onScroll);
            ro.disconnect();
        };
    }, []);

    useEffect(() => {
        const toc = tocRef.current;
        if (!toc || !activeId) return;
        const activeEl = toc.querySelector(`[data-toc-id="${CSS.escape(activeId)}"]`);
        if (activeEl) {
            const tocTop = toc.getBoundingClientRect().top;
            const elTop = activeEl.getBoundingClientRect().top;
            if (elTop < tocTop + 24 || elTop > tocTop + toc.clientHeight - 24) {
                activeEl.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
            }
        }
    }, [activeId]);

    const onTocClick = (e: React.MouseEvent, id: string) => {
        e.preventDefault();
        const el = document.getElementById(id);
        if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' });
        setActiveId(id);
    };

    return (
        <div style={{ display: 'flex', flexDirection: 'column', minHeight: 0, flex: 1 }}>
            <div style={{ display: 'flex', gap: 16, alignItems: 'flex-start', minHeight: 0 }}>
                <aside
                    ref={tocRef}
                    style={{
                        width: TOC_WIDTH,
                        flexShrink: 0,
                        position: 'sticky',
                        top: 12,
                        alignSelf: 'flex-start',
                        maxHeight: 'calc(100vh - 120px)',
                        overflowY: 'auto',
                        padding: '8px 8px 12px',
                        background: '#ffffff',
                        border: '1px solid #eef2f7',
                        borderRadius: 8,
                    }}
                >
                    <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12, color: '#64748b', marginBottom: 8, padding: '0 4px' }}>
                        <ReadOutlined />
                        <span style={{ fontWeight: 600 }}>本文目录</span>
                    </div>
                    <ul style={{ listStyle: 'none', margin: 0, padding: 0 }}>
                        {tocItems.map((h) => {
                            const isActive = activeId === h.id;
                            return (
                                <li key={h.id} data-toc-id={h.id}>
                                    <a
                                        href={'#' + h.id}
                                        onClick={(e) => onTocClick(e, h.id)}
                                        style={{
                                            display: 'block',
                                            padding: h.level === 1 ? '6px 10px' : '6px 10px 6px 22px',
                                            borderLeft: `3px solid ${isActive ? ACCENT : 'transparent'}`,
                                            background: isActive ? ACCENT_BG : 'transparent',
                                            color: isActive ? ACCENT : '#475569',
                                            fontWeight: isActive ? 600 : 400,
                                            fontSize: 13,
                                            lineHeight: 1.5,
                                            textDecoration: 'none',
                                            borderRadius: isActive ? '0 4px 4px 0' : 4,
                                            whiteSpace: 'nowrap',
                                            overflow: 'hidden',
                                            textOverflow: 'ellipsis',
                                        }}
                                    >
                                        {h.text}
                                    </a>
                                </li>
                            );
                        })}
                    </ul>
                </aside>

                <article
                    ref={contentRef}
                    style={{
                        flex: 1,
                        minWidth: 0,
                        background: '#ffffff',
                        border: '1px solid #eef2f7',
                        borderRadius: 8,
                        padding: '24px 32px',
                        lineHeight: 1.75,
                        color: '#0f172a',
                        overflowY: 'auto',
                        maxHeight: 'calc(100vh - 120px)',
                    }}
                >
                    <ReactMarkdown
                        remarkPlugins={[remarkGfm as never]}
                        rehypePlugins={[rehypeSlug as never]}
                        components={{
                            code({ inline, className, children, ...props }: any) {
                                const match = /language-(\w+)/.exec(className || '');
                                if (inline || !match) {
                                    return (
                                        <code
                                            className={className}
                                            style={{
                                                background: ACCENT_BG,
                                                color: '#0f766e',
                                                padding: '1px 6px',
                                                borderRadius: 4,
                                                fontSize: '0.92em',
                                                fontFamily: 'ui-monospace, SFMono-Regular, Menlo, monospace',
                                            }}
                                            {...props}
                                        >
                                            {children}
                                        </code>
                                    );
                                }
                                return (
                                    <SyntaxHighlighter
                                        language={match[1]}
                                        style={oneDark as any}
                                        customStyle={{ margin: '12px 0', borderRadius: 6, fontSize: 13, background: '#1e293b' }}
                                    >
                                        {String(children).replace(/\n$/, '')}
                                    </SyntaxHighlighter>
                                );
                            },
                            h1: ({ node, children }: any) => (
                                <h1 id={node?.properties?.id} style={{ fontSize: 22, fontWeight: 700, margin: '8px 0 16px', borderBottom: '1px solid #eef2f7', paddingBottom: 8, scrollMarginTop: 16 }}>
                                    {children}
                                </h1>
                            ),
                            h2: ({ node, children }: any) => (
                                <h2 id={node?.properties?.id} style={{ fontSize: 18, fontWeight: 700, margin: '24px 0 12px', color: '#0f172a', scrollMarginTop: 16 }}>
                                    {children}
                                </h2>
                            ),
                            h3: ({ node, children }: any) => (
                                <h3 id={node?.properties?.id} style={{ fontSize: 15, fontWeight: 600, margin: '16px 0 8px', color: '#334155', scrollMarginTop: 16 }}>
                                    {children}
                                </h3>
                            ),
                            p: ({ children }: any) => <p style={{ margin: '8px 0', color: '#1f2937' }}>{children}</p>,
                            ul: ({ children }: any) => <ul style={{ margin: '8px 0', paddingLeft: 22 }}>{children}</ul>,
                            ol: ({ children }: any) => <ol style={{ margin: '8px 0', paddingLeft: 22 }}>{children}</ol>,
                            li: ({ children }: any) => <li style={{ margin: '4px 0' }}>{children}</li>,
                            blockquote: ({ children }: any) => (
                                <blockquote style={{ margin: '12px 0', padding: '8px 14px', borderLeft: `3px solid ${ACCENT}`, background: ACCENT_BG, color: '#475569', borderRadius: 4 }}>
                                    {children}
                                </blockquote>
                            ),
                            table: ({ children }: any) => (
                                <div style={{ overflowX: 'auto', margin: '12px 0' }}>
                                    <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 13 }}>{children}</table>
                                </div>
                            ),
                            th: ({ children }: any) => (
                                <th style={{ padding: '8px 10px', background: '#f8fafc', border: '1px solid #e2e8f0', textAlign: 'left', fontWeight: 600, color: '#334155' }}>
                                    {children}
                                </th>
                            ),
                            td: ({ children }: any) => (
                                <td style={{ padding: '8px 10px', border: '1px solid #e2e8f0', color: '#1f2937' }}>{children}</td>
                            ),
                            a: ({ href, children }: any) =>
                                /^https?:\/\//i.test(href || '') ? (
                                    <a href={href} target="_blank" rel="noopener noreferrer" style={{ color: ACCENT }}>
                                        {children}
                                    </a>
                                ) : (
                                    <a href={href} style={{ color: ACCENT }}>
                                        {children}
                                    </a>
                                ),
                            hr: () => <hr style={{ border: 'none', borderTop: '1px solid #eef2f7', margin: '20px 0' }} />,
                        }}
                    >
                        {String(docMarkdown)}
                    </ReactMarkdown>
                </article>
            </div>
        </div>
    );
};

export default ComponentDoc;
