package com.aiproject.init.service.settings;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface SettingsRepo extends MongoRepository<SettingsDoc, String> {
}
