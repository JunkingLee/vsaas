package com.vsaas.common.core;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e, HttpServletResponse res) {
        // 401/403 同步到 HTTP 状态码，便于网关、监控和前端统一处理
        if (e.getCode() == 401 || e.getCode() == 403) {
            res.setStatus(e.getCode());
        }
        return Result.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class, IllegalArgumentException.class})
    public Result<?> handleBadRequest(Exception e, HttpServletResponse res) {
        res.setStatus(400);
        log.debug("bad request: {}", e.getMessage());
        return Result.fail(400, "请求参数不合法");
    }

    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e, HttpServletResponse res) {
        log.error("unhandled exception", e);
        res.setStatus(500);
        return Result.fail(500, "系统繁忙，请稍后重试");
    }
}
