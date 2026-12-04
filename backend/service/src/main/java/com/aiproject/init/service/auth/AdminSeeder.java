package com.aiproject.init.service.auth;

import com.aiproject.init.service.config.AppProps;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 种子账号：没有任何超级管理员时创建 admin，密码取 app.seed-password。
 */
@Configuration
public class AdminSeeder {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    @Bean
    public ApplicationRunner seedAdmin(AdminUserRepo repo, AppProps props, Clock clock) {
        return args -> {
            long supers = repo.findAll().stream()
                    .filter(u -> AdminUserDoc.ROLE_ADMIN.equals(u.role))
                    .count();
            if (supers > 0) {
                return;
            }
            AdminUserDoc doc = new AdminUserDoc();
            doc.username = "admin";
            doc.passwordHash = AuthService.hash(props.seedPassword());
            doc.role = AdminUserDoc.ROLE_ADMIN;
            doc.enabled = true;
            doc.createdAt = clock.instant();
            repo.save(doc);
            log.info("已创建种子超级管理员 admin");
        };
    }
}
