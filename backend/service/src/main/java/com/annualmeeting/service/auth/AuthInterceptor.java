package com.annualmeeting.service.auth;

import com.annualmeeting.contract.common.ApiResponse;
import com.annualmeeting.service.auth.JwtService.AuthUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 单入口鉴权：按 cmd/mode 判定是否需要登录、是否只允许超级管理员。
 * 免登录集合与设计文档 §4 的“鉴权=免”一一对应。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_USER = "annualMeeting.authUser";

    private static final Set<String> PUBLIC_MODES = Set.of(
            "system.health",
            "auth.login",
            "event.detail",
            "wechat.oauthUrl",
            "wechat.callback",
            "booking.current",
            "booking.create",
            "signin.scan",
            "poster.assetList",
            "poster.create",
            "poster.gallery",
            "poster.claim",
            "file.image"
    );

    private final JwtService jwt;
    private final AdminUserRepo repo;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(JwtService jwt, AdminUserRepo repo, ObjectMapper objectMapper) {
        this.jwt = jwt;
        this.repo = repo;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String cmd = request.getParameter("cmd");
        String mode = request.getParameter("mode");
        String key = (cmd == null ? "" : cmd) + "." + (mode == null ? "" : mode);

        if (PUBLIC_MODES.contains(key)) {
            return true;
        }

        String token = resolveToken(request);
        if (token == null) {
            write(response, 401, "请先登录");
            return false;
        }
        AuthUser user;
        try {
            user = jwt.parse(token);
        } catch (Exception ex) {
            write(response, 401, "登录已过期，请重新登录");
            return false;
        }
        AdminUserDoc account = repo.findByUsername(user.username()).orElse(null);
        if (account == null || !account.enabled || user.sessionId() == null) {
            write(response, 401, "登录状态已失效，请重新登录");
            return false;
        }
        if (account.currentSessionId == null
                || !account.currentSessionId.equals(user.sessionId())) {
            write(response, 401, "账号已在其他地方登录，当前设备已被迫下线");
            return false;
        }
        request.setAttribute(ATTR_USER, user);

        if ("admin".equals(cmd) && !user.isSuperAdmin()) {
            write(response, 403, "仅超级管理员可访问");
            return false;
        }
        return true;
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        String token = request.getHeader("X-Token");
        if (token != null && !token.isBlank()) {
            return token;
        }
        String queryToken = request.getParameter("token");
        return queryToken == null || queryToken.isBlank() ? null : queryToken;
    }

    private void write(HttpServletResponse response, int status, String msg) throws Exception {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(status, msg)));
    }
}
