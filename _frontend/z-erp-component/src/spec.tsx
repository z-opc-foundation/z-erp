import React, { useState } from 'react';
import { Form, Modal } from 'antd';
import type { FormInstance } from 'antd';

/** 统一错误文案提取（优先取后端 Result 信封里的 message）。 */
export function errText(e: any): string {
    return e?.response?.data?.message || e?.message || String(e ?? '未知错误');
}

interface CrudModalProps {
    form: FormInstance;
    title: React.ReactNode;
    open: boolean;
    onClose: () => void;
    onOk: () => Promise<void> | void;
    width?: number;
    children: React.ReactNode;
}

/**
 * 新建/编辑弹窗统一封装（lead 008 §19）：
 * - 新建与编辑共用同一个 Modal + Form（destroyOnHidden）；
 * - maskClosable=false，点遮罩不会误关；
 * - 提交期间确认按钮 loading，防双击双写；
 * - 表单被改动过再关闭需二次确认（放弃未保存的修改？）；
 * - 取消/放弃后 resetFields，避免上次数据泄漏进下一次新建。
 */
export function CrudModal({ form, title, open, onClose, onOk, width = 560, children }: CrudModalProps) {
    const [submitting, setSubmitting] = useState(false);

    const resetAndClose = () => {
        form.resetFields();
        onClose();
    };

    const handleCancel = () => {
        if (!form.isFieldsTouched()) {
            resetAndClose();
            return;
        }
        Modal.confirm({
            title: '放弃未保存的修改？',
            content: '关闭后本次填写的内容不会保存。',
            okText: '放弃',
            okButtonProps: { danger: true },
            cancelText: '继续编辑',
            onOk: resetAndClose,
        });
    };

    const handleOk = async () => {
        setSubmitting(true);
        try {
            await onOk();
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <Modal
            title={title}
            open={open}
            maskClosable={false}
            destroyOnHidden
            width={width}
            okButtonProps={{ loading: submitting }}
            onCancel={handleCancel}
            onOk={handleOk}
        >
            {children}
        </Modal>
    );
}
