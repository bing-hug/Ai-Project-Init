package com.aiproject.init.service.common;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/**
 * 前端传来的时间可能是带时区的 ISO 串，也可能是 datetime-local 的本地串，统一转 Instant。
 */
public final class TimeParser {

    private TimeParser() {
    }

    public static Instant parse(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            throw BizException.badRequest("请填写" + fieldLabel);
        }
        String value = raw.trim();
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException ignored) {
            // 继续尝试其它格式
        }
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeParseException ignored) {
            // 继续尝试本地时间
        }
        try {
            return LocalDateTime.parse(value).atZone(ZoneId.systemDefault()).toInstant();
        } catch (DateTimeParseException ex) {
            throw BizException.badRequest(fieldLabel + "格式不正确");
        }
    }
}
