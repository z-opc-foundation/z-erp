package com.zifang.z.erp.web.config;

import com.zifang.util.core.meta.Result;
import com.zifang.util.core.meta.ResultCode;
import com.zifang.z.erp.core.common.exception.ErpBusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * z-erp 统一异常出口：业务异常原样透传；参数/唯一约束/未知路径给出可读提示；
 * 未预期异常只记服务端日志，响应不泄漏堆栈。
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class ErpExceptionAdvice {

    private static final Logger log = LoggerFactory.getLogger(ErpExceptionAdvice.class);

    @ExceptionHandler(ErpBusinessException.class)
    public Result<Void> handleBusiness(ErpBusinessException ex) {
        return Result.<Void>fail(ex.getMessage()).code(ex.getCode() == null
                ? ResultCode.PARAM_VALID_ERROR.getCode() : ex.getCode());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleNotReadable(HttpMessageNotReadableException ex) {
        return Result.<Void>fail("请求体格式错误").code(ResultCode.PARAM_VALID_ERROR.getCode());
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public Result<Void> handleBadParam(Exception ex) {
        return Result.<Void>fail("请求参数缺失或格式错误").code(ResultCode.PARAM_VALID_ERROR.getCode());
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public Result<Void> handleDuplicateKey(DuplicateKeyException ex) {
        log.warn("z-erp 唯一约束冲突: {}", ex.getMostSpecificCause().getMessage());
        return Result.<Void>fail("数据已存在（唯一约束冲突），请检查是否重复提交").code(ResultCode.PARAM_VALID_ERROR.getCode());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Result<Void>> handleNotFound(NoResourceFoundException ex) {
        return ResponseEntity.status(404).body(Result.<Void>fail("接口不存在").code(404));
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleUnexpected(Exception ex) {
        log.error("z-erp 未预期异常", ex);
        return Result.<Void>fail("服务器内部错误，请稍后重试").code(500);
    }
}
