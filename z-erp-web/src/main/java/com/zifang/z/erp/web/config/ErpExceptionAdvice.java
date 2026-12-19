package com.zifang.z.erp.web.config;

import com.zifang.util.core.meta.Result;
import com.zifang.util.core.meta.ResultCode;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * z-erp 业务异常透传：把 {@link ErpBusinessException} 的原始提示与错误码原样返回前端。
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class ErpExceptionAdvice {

    @ExceptionHandler(ErpBusinessException.class)
    public Result<Void> handleBusiness(ErpBusinessException ex) {
        return Result.<Void>fail(ex.getMessage()).code(ex.getCode() == null
                ? ResultCode.PARAM_VALID_ERROR.getCode() : ex.getCode());
    }
}
