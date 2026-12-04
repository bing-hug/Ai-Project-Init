package com.aiproject.init.service.settings;

import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 全局配置单文档：AI 供应商、模型、密钥，保存后即时生效。
 */
@Document("settings")
public class SettingsDoc {

    public static final String SINGLETON_ID = "global";

    @Id
    public String id = SINGLETON_ID;

    public AiConfig aiConfig = new AiConfig();

    public static class AiConfig {
        /** 当前生效的协议：volcengine / openai / mock。 */
        public String provider = "volcengine";
        public String model = "doubao-seedream-4-0-250828";
        public String apiKey = "";
        public String baseUrl = "https://ark.cn-beijing.volces.com/api/v3";
        public String activeProviderId = "volcengine";
        public List<AiProvider> providers = new ArrayList<>();
    }

    /** 前端可增删改的供应商预设，密钥只保存在服务端。 */
    public static class AiProvider {
        public String id;
        public String name;
        public String protocol;
        public String baseUrl;
        public String model;
        public String apiKey;
        public boolean builtin;
    }
}
