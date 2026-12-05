package com.annualmeeting.service.auth;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.annualmeeting.service.auth.JwtService.AuthUser;
import com.annualmeeting.service.common.BizException;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * 登录、当前登录人、改密。密码只存 bcrypt 哈希。
 */
@Service
public class AuthService {

    private final AdminUserRepo repo;
    private final JwtService jwt;
    private final Clock clock;

    public AuthService(AdminUserRepo repo, JwtService jwt, Clock clock) {
        this.repo = repo;
        this.jwt = jwt;
        this.clock = clock;
    }

    public Map<String, Object> login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw BizException.badRequest("请输入账号与密码");
        }
        AdminUserDoc user = repo.findByUsername(username.trim())
                .orElseThrow(() -> BizException.unauthorized("账号或密码不正确"));
        if (!user.enabled) {
            throw BizException.forbidden("账号已停用，请联系超级管理员");
        }
        boolean ok = BCrypt.verifyer().verify(password.toCharArray(), user.passwordHash).verified;
        if (!ok) {
            throw BizException.unauthorized("账号或密码不正确");
        }
        user.lastLoginAt = clock.instant();
        user.currentSessionId = UUID.randomUUID().toString();
        repo.save(user);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", jwt.issue(user.username, user.role, user.currentSessionId));
        data.put("username", user.username);
        data.put("role", user.role);
        data.put("expiresAt", jwt.expiresAt().toString());
        return data;
    }

    public Map<String, Object> me(AuthUser authUser) {
        AdminUserDoc user = repo.findByUsername(authUser.username())
                .orElseThrow(() -> BizException.unauthorized("登录已过期，请重新登录"));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("username", user.username);
        data.put("role", user.role);
        data.put("lastLoginAt", user.lastLoginAt == null ? null : user.lastLoginAt.toString());
        return data;
    }

    public void changePassword(AuthUser authUser, String oldPassword, String newPassword) {
        AdminUserDoc user = repo.findByUsername(authUser.username())
                .orElseThrow(() -> BizException.unauthorized("登录已过期，请重新登录"));
        if (!BCrypt.verifyer().verify(oldPassword == null ? new char[0] : oldPassword.toCharArray(),
                user.passwordHash).verified) {
            throw BizException.badRequest("原密码不正确");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw BizException.badRequest("新密码至少 6 位");
        }
        user.passwordHash = BCrypt.withDefaults().hashToString(10, newPassword.toCharArray());
        repo.save(user);
    }

    public static String hash(String raw) {
        return BCrypt.withDefaults().hashToString(10, raw.toCharArray());
    }
}
