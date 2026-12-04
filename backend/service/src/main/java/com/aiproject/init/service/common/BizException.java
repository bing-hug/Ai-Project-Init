package com.aiproject.init.service.common;

import org.springframework.http.HttpStatus;

/**
 * 业务异常：携带 HTTP 状态码与可直接展示给用户的提示。
 */
public class BizException extends RuntimeException {

    private final int status;

    public BizException(int status, String message) {
        super(message);
        this.status = status;
    }

    public static BizException badRequest(String message) {
        return new BizException(HttpStatus.BAD_REQUEST.value(), message);
    }

    public static BizException unauthorized(String message) {
        return new BizException(HttpStatus.UNAUTHORIZED.value(), message);
    }

    public static BizException forbidden(String message) {
        return new BizException(HttpStatus.FORBIDDEN.value(), message);
    }

    public static BizException notFound(String message) {
        return new BizException(HttpStatus.NOT_FOUND.value(), message);
    }

    public int status() {
        return status;
    }
}
