package com.annualmeeting.service.auth;

import com.annualmeeting.service.common.BizException;
import com.annualmeeting.service.config.AppProps;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

/**
 * JWT 负责签名与有效期，会话唯一性由管理员当前 sessionId 保证。
 */
@Component
public class JwtService {

    private final SecretKey key;
    private final int ttlHours;
    private final Clock clock;

    public JwtService(AppProps props, Clock clock) {
        this.key = Keys.hmacShaKeyFor(props.jwtSecret().getBytes(StandardCharsets.UTF_8));
        this.ttlHours = props.tokenTtlHours();
        this.clock = clock;
    }

    public String issue(String username, String role, String sessionId) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .claim("sid", sessionId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlHours * 3600L)))
                .signWith(key)
                .compact();
    }

    public String issueVisitor(String openid) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(openid)
                .claim("typ", "visitor")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlHours * 3600L)))
                .signWith(key)
                .compact();
    }

    public String parseVisitor(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token).getPayload();
            if (!"visitor".equals(claims.get("typ", String.class)) || claims.getSubject().isBlank()) {
                throw BizException.unauthorized("微信身份已失效，请重新授权");
            }
            return claims.getSubject();
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            throw BizException.unauthorized("微信身份已失效，请重新授权");
        }
    }

    public Instant expiresAt() {
        return clock.instant().plusSeconds(ttlHours * 3600L);
    }

    public AuthUser parse(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token).getPayload();
            String role = claims.get("role", String.class);
            String sessionId = claims.get("sid", String.class);
            return new AuthUser(claims.getSubject(), role, sessionId);
        } catch (Exception ex) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
    }

    public record AuthUser(String username, String role, String sessionId) {
        public boolean isSuperAdmin() {
            return AdminUserDoc.ROLE_ADMIN.equals(role);
        }
    }
}
