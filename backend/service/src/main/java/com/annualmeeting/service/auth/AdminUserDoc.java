package com.annualmeeting.service.auth;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 后台账号。role：ADMIN 超级管理员（可进管理员管理）、MANAGER 普通管理员。
 */
@Document("admin_user")
public class AdminUserDoc {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_MANAGER = "MANAGER";

    @Id
    public String id;

    @Indexed(unique = true)
    public String username;

    public String passwordHash;

    public String role;

    public boolean enabled = true;

    public Instant createdAt;

    public Instant lastLoginAt;

    public String currentSessionId;
}
