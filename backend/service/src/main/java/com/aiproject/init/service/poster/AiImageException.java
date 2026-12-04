package com.aiproject.init.service.poster;

/**
 * AI 生成失败：无降级、无保底，直接让页面提示重试。
 */
public class AiImageException extends RuntimeException {

    public AiImageException(String message, Throwable cause) {
        super(message, cause);
    }

    public AiImageException(String message) {
        super(message);
    }
}
