package com.aiproject.init.service.auth;

import com.aiproject.init.service.common.BizException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 管理员管理：只有超级管理员可进，且不能把最后一个超级管理员停用或降级。
 */
@Service
public class AdminManageService {

    private final AdminUserRepo repo;
    private final Clock clock;

    public AdminManageService(AdminUserRepo repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    public List<Map<String, Object>> list() {
        List<Map<String, Object>> rows = new ArrayList<>();
        repo.findAll().stream()
                .sorted((a, b) -> a.username.compareTo(b.username))
                .forEach(user -> rows.add(view(user)));
        return rows;
    }

    public Map<String, Object> create(String username, String password, String role) {
        String name = username == null ? "" : username.trim();
        if (name.length() < 2) {
            throw BizException.badRequest("账号至少 2 个字符");
        }
        if (password == null || password.length() < 6) {
            throw BizException.badRequest("初始密码至少 6 位");
        }
        if (repo.existsByUsername(name)) {
            throw BizException.badRequest("账号已存在：" + name);
        }
        AdminUserDoc doc = new AdminUserDoc();
        doc.username = name;
        doc.passwordHash = AuthService.hash(password);
        doc.role = normalizeRole(role);
        doc.enabled = true;
        doc.createdAt = clock.instant();
        repo.save(doc);
        return view(doc);
    }

    public Map<String, Object> updateRole(String id, String role) {
        AdminUserDoc doc = mustFind(id);
        String next = normalizeRole(role);
        if (!AdminUserDoc.ROLE_ADMIN.equals(next) && AdminUserDoc.ROLE_ADMIN.equals(doc.role)) {
            ensureNotLastSuper(doc, "不能降级最后一个超级管理员");
        }
        doc.role = next;
        repo.save(doc);
        return view(doc);
    }

    public void resetPassword(String id, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw BizException.badRequest("新密码至少 6 位");
        }
        AdminUserDoc doc = mustFind(id);
        doc.passwordHash = AuthService.hash(newPassword);
        repo.save(doc);
    }

    public Map<String, Object> setEnabled(String id, boolean enabled) {
        AdminUserDoc doc = mustFind(id);
        if (!enabled) {
            if (AdminUserDoc.ROLE_ADMIN.equals(doc.role)) {
                ensureNotLastSuper(doc, "不能停用最后一个超级管理员");
            }
        }
        doc.enabled = enabled;
        repo.save(doc);
        return view(doc);
    }

    private void ensureNotLastSuper(AdminUserDoc target, String message) {
        long supers = repo.findAll().stream()
                .filter(u -> AdminUserDoc.ROLE_ADMIN.equals(u.role) && u.enabled)
                .count();
        if (supers <= 1) {
            throw BizException.badRequest(message);
        }
    }

    private AdminUserDoc mustFind(String id) {
        return repo.findById(id).orElseThrow(() -> BizException.notFound("账号不存在"));
    }

    private String normalizeRole(String role) {
        return AdminUserDoc.ROLE_ADMIN.equals(role) ? AdminUserDoc.ROLE_ADMIN : AdminUserDoc.ROLE_MANAGER;
    }

    private Map<String, Object> view(AdminUserDoc doc) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", doc.id);
        row.put("username", doc.username);
        row.put("role", doc.role);
        row.put("enabled", doc.enabled);
        row.put("createdAt", doc.createdAt == null ? null : doc.createdAt.toString());
        row.put("lastLoginAt", doc.lastLoginAt == null ? null : doc.lastLoginAt.toString());
        return row;
    }
}
