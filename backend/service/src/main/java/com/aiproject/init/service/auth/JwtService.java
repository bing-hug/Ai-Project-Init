package com.aiproject.init.service.auth;

import com.aiproject.init.service.common.BizException;
import com.aiproject.init.service.config.AppProps;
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
 * 无状态 JWT：签发与校验都只用密钥，不落库、不依赖 Redis。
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

    public String issue(String username, String role) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlHours * 3600L)))
                .signWith(key)
                .compact();
    }

    public Instant expiresAt() {
        return clock.instant().plusSeconds(ttlHours * 3600L);
    }

    public AuthUser parse(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload();
            String role = claims.get("role", String.class);
            return new AuthUser(claims.getSubject(), role);
        } catch (Exception ex) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
    }

    public record AuthUser(String username, String role) {
        public boolean isSuperAdmin() {
            return AdminUserDoc.ROLE_ADMIN.equals(role);
        }
    }
}
