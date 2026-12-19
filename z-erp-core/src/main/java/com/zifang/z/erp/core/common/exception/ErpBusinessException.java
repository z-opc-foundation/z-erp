package com.zifang.z.erp.core.common.exception;

import com.zifang.util.core.meta.ResultCode;

/**
 * ERP 业务异常（携带业务错误码，由 web 层统一 Advisor 透传提示）。
 */
public class ErpBusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final Integer code;

    public ErpBusinessException(String message) {
        super(message);
        this.code = ResultCode.PARAM_VALID_ERROR.getCode();
    }

    public ErpBusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public ErpBusinessException(ResultCode resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
    }

    public Integer getCode() {
        return code;
    }
}
