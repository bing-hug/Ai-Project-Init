package com.aiproject.init.service.signin;

import com.aiproject.init.service.config.AppProps;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * 签到码 = bookingId.eventId.sig，sig 为 HMAC-SHA256(secret, bookingId|eventId) 的 base64url 前 16 位。
 * 服务端只验签，不存码。
 */
@Component
public class SignCodes {

    private final byte[] secret;

    public SignCodes(AppProps props) {
        this.secret = props.jwtSecret().getBytes(StandardCharsets.UTF_8);
    }

    public String code(String bookingId, String eventId) {
        return bookingId + "." + eventId + "." + sign(bookingId, eventId);
    }

    public String sign(String bookingId, String eventId) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            byte[] raw = mac.doFinal((bookingId + "|" + eventId).getBytes(StandardCharsets.UTF_8));
            String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
            return encoded.substring(0, 16);
        } catch (Exception ex) {
            throw new IllegalStateException("签到码签名失败", ex);
        }
    }

    /**
     * 解析并验签；格式不对或签名不匹配都返回 null。
     */
    public Parsed parse(String code) {
        if (code == null) {
            return null;
        }
        String[] parts = code.trim().split("\\.");
        if (parts.length != 3 || parts[0].isBlank() || parts[1].isBlank() || parts[2].isBlank()) {
            return null;
        }
        String expected = sign(parts[0], parts[1]);
        boolean match = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8));
        return match ? new Parsed(parts[0], parts[1]) : null;
    }

    public record Parsed(String bookingId, String eventId) {
    }
}
