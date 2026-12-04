package com.aiproject.init.service.auth;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AdminUserRepo extends MongoRepository<AdminUserDoc, String> {

    Optional<AdminUserDoc> findByUsername(String username);

    boolean existsByUsername(String username);

    long countByRole(String role);
}
