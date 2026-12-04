package com.aiproject.init.service.settings;

import com.aiproject.init.service.common.BizException;
import com.aiproject.init.service.poster.HttpAiImageClient;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * 读取/保存 AI 配置。对外展示时密钥打码，只有内部取用时才拿明文。
 * 供应商预设保存在 settings.aiConfig.providers，当前生效的值仍写入 provider/model/baseUrl/apiKey，
 * 这样出图链路不需要感知预设列表。
 */
@Service
public class SettingsService {

    private static final String VOLCENGINE_BASE = "https://ark.cn-beijing.volces.com/api/v3";
    private static final String VOLCENGINE_MODEL = "doubao-seedream-4-0-250828";
    private static final String OPENAI_BASE = "https://api.openai.com/v1";
    private static final String OPENAI_MODEL = "gpt-image-1";
    private static final Set<String> PROTOCOLS = Set.of("mock", "openai", "volcengine");

    private final SettingsRepo repo;

    public SettingsService(SettingsRepo repo) {
        this.repo = repo;
    }

    public SettingsDoc internal() {
        SettingsDoc doc = repo.findById(SettingsDoc.SINGLETON_ID).orElseGet(() -> {
            SettingsDoc created = new SettingsDoc();
            return repo.save(created);
        });
        if (ensureProviders(doc)) {
            repo.save(doc);
        }
        return doc;
    }

    public Map<String, Object> get() {
        SettingsDoc.AiConfig config = internal().aiConfig;
        String key = effectiveApiKey();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("provider", config.provider);
        data.put("model", config.model);
        data.put("baseUrl", config.baseUrl);
        data.put("hasKey", !key.isBlank());
        data.put("apiKeyMasked", mask(key));
        data.put("activeProviderId", config.activeProviderId);
        List<Map<String, Object>> providers = new ArrayList<>();
        for (SettingsDoc.AiProvider provider : config.providers) {
            boolean active = provider.id != null && provider.id.equals(config.activeProviderId);
            String providerKey = provider.apiKey != null && !provider.apiKey.isBlank()
                    ? provider.apiKey : active ? key : "";
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", provider.id);
            row.put("name", provider.name);
            row.put("protocol", provider.protocol);
            row.put("baseUrl", provider.baseUrl);
            row.put("model", provider.model);
            row.put("builtin", provider.builtin);
            row.put("hasKey", !providerKey.isBlank());
            row.put("apiKeyMasked", mask(providerKey));
            providers.add(row);
        }
        data.put("providers", providers);
        return data;
    }

    /** 页面没填 Key 时，允许部署环境用 ARK_API_KEY 兜底。 */
    public String effectiveApiKey() {
        SettingsDoc.AiConfig config = internal().aiConfig;
        if (config.apiKey != null && !config.apiKey.isBlank()) {
            return config.apiKey;
        }
        if (HttpAiImageClient.isVolcengine(config.provider)) {
            String env = System.getenv("ARK_API_KEY");
            if (env != null && !env.isBlank()) {
                return env.trim();
            }
        }
        return "";
    }

    public Map<String, Object> save(String provider, String model, String apiKey, String baseUrl) {
        SettingsDoc doc = internal();
        SettingsDoc.AiConfig config = doc.aiConfig == null ? new SettingsDoc.AiConfig() : doc.aiConfig;
        if (provider != null && !provider.isBlank()) {
            String normalized = normalizeProtocol(provider);
            if (!PROTOCOLS.contains(normalized)) {
                throw BizException.badRequest("不支持的 AI 供应商");
            }
            config.provider = normalized;
        }
        if (model != null) {
            config.model = model.trim();
        }
        if (baseUrl != null) {
            config.baseUrl = baseUrl.trim();
        }
        if (apiKey != null && !apiKey.isBlank()) {
            config.apiKey = apiKey.trim();
        }
        SettingsDoc.AiProvider active = findIn(config.providers, config.activeProviderId);
        if (active == null || !config.provider.equals(active.protocol)) {
            active = findIn(config.providers, config.provider);
            config.activeProviderId = active == null ? config.provider : active.id;
        }
        if (active != null) {
            active.protocol = config.provider;
            active.model = config.model;
            active.baseUrl = config.baseUrl;
            if (config.apiKey != null && !config.apiKey.isBlank()) {
                active.apiKey = config.apiKey;
            }
            applyProviderDefaults(config, active);
        }
        doc.aiConfig = config;
        repo.save(doc);
        return get();
    }

    public Map<String, Object> saveProvider(Map<String, Object> body) {
        SettingsDoc doc = internal();
        SettingsDoc.AiConfig config = doc.aiConfig;
        String id = text(body.get("id"));
        SettingsDoc.AiProvider provider;
        if (id.isBlank()) {
            provider = new SettingsDoc.AiProvider();
            provider.id = "p-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            provider.builtin = false;
            config.providers.add(provider);
        } else {
            provider = findIn(config.providers, id);
            if (provider == null) {
                throw BizException.notFound("供应商不存在");
            }
        }
        String name = text(body.get("name"));
        String protocol = normalizeProtocol(text(body.get("protocol")));
        if (name.isBlank()) {
            throw BizException.badRequest("请填写供应商名称");
        }
        if (!PROTOCOLS.contains(protocol)) {
            throw BizException.badRequest("请选择接口类型");
        }
        if (provider.builtin && !protocol.equals(provider.protocol)) {
            throw BizException.badRequest("内置供应商的接口类型不可修改");
        }
        provider.name = name;
        provider.protocol = protocol;
        provider.model = text(body.get("model"));
        provider.baseUrl = text(body.get("baseUrl"));
        String apiKey = text(body.get("apiKey"));
        if (!apiKey.isBlank()) {
            provider.apiKey = apiKey;
        }
        applyProviderDefaults(null, provider);
        if (provider.id.equals(config.activeProviderId)) {
            activateValues(config, provider);
        }
        repo.save(doc);
        return get();
    }

    public Map<String, Object> activateProvider(String id) {
        SettingsDoc doc = internal();
        SettingsDoc.AiProvider provider = findIn(doc.aiConfig.providers, id);
        if (provider == null) {
            throw BizException.notFound("供应商不存在");
        }
        activateValues(doc.aiConfig, provider);
        repo.save(doc);
        return get();
    }

    public void deleteProvider(String id) {
        SettingsDoc doc = internal();
        SettingsDoc.AiProvider provider = findIn(doc.aiConfig.providers, id);
        if (provider == null) {
            return;
        }
        if (provider.builtin) {
            throw BizException.badRequest("内置供应商不可删除");
        }
        if (id.equals(doc.aiConfig.activeProviderId)) {
            throw BizException.badRequest("当前使用中的供应商不可删除，请先切换");
        }
        doc.aiConfig.providers.remove(provider);
        repo.save(doc);
    }

    private void activateValues(SettingsDoc.AiConfig config, SettingsDoc.AiProvider provider) {
        config.provider = provider.protocol;
        config.model = provider.model;
        config.baseUrl = provider.baseUrl;
        config.apiKey = provider.apiKey == null ? "" : provider.apiKey;
        config.activeProviderId = provider.id;
    }

    /** 老数据没有预设列表时补齐三个内置供应商，保留当前生效配置。 */
    private boolean ensureProviders(SettingsDoc doc) {
        if (doc.aiConfig == null) {
            doc.aiConfig = new SettingsDoc.AiConfig();
        }
        SettingsDoc.AiConfig config = doc.aiConfig;
        boolean changed = false;
        if (config.providers == null) {
            config.providers = new ArrayList<>();
            changed = true;
        }
        if (findIn(config.providers, "volcengine") == null) {
            SettingsDoc.AiProvider provider = new SettingsDoc.AiProvider();
            provider.id = "volcengine";
            provider.name = "字节 · 火山方舟（Seedream）";
            provider.protocol = "volcengine";
            provider.builtin = true;
            provider.baseUrl = "volcengine".equals(config.provider) && notBlank(config.baseUrl)
                    ? config.baseUrl : VOLCENGINE_BASE;
            provider.model = "volcengine".equals(config.provider) && notBlank(config.model)
                    ? config.model : VOLCENGINE_MODEL;
            provider.apiKey = "volcengine".equals(config.provider) ? config.apiKey : "";
            config.providers.add(0, provider);
            changed = true;
        }
        if (findIn(config.providers, "openai") == null) {
            SettingsDoc.AiProvider provider = new SettingsDoc.AiProvider();
            provider.id = "openai";
            provider.name = "OpenAI 兼容";
            provider.protocol = "openai";
            provider.builtin = true;
            provider.baseUrl = "openai".equals(config.provider) && notBlank(config.baseUrl)
                    ? config.baseUrl : OPENAI_BASE;
            provider.model = "openai".equals(config.provider) && notBlank(config.model)
                    ? config.model : OPENAI_MODEL;
            provider.apiKey = "openai".equals(config.provider) ? config.apiKey : "";
            config.providers.add(provider);
            changed = true;
        }
        if (findIn(config.providers, "mock") == null) {
            SettingsDoc.AiProvider provider = new SettingsDoc.AiProvider();
            provider.id = "mock";
            provider.name = "本地演示（mock）";
            provider.protocol = "mock";
            provider.builtin = true;
            provider.baseUrl = "";
            provider.model = "mock-stylize-v1";
            provider.apiKey = "";
            config.providers.add(provider);
            changed = true;
        }
        if (config.activeProviderId == null || findIn(config.providers, config.activeProviderId) == null) {
            config.activeProviderId = findIn(config.providers, config.provider) != null
                    ? config.provider : "volcengine";
            changed = true;
        }
        return changed;
    }

    private SettingsDoc.AiProvider findIn(List<SettingsDoc.AiProvider> providers, String id) {
        if (id == null) {
            return null;
        }
        for (SettingsDoc.AiProvider provider : providers) {
            if (id.equals(provider.id)) {
                return provider;
            }
        }
        return null;
    }

    private void applyProviderDefaults(SettingsDoc.AiConfig config, SettingsDoc.AiProvider provider) {
        if (provider == null) {
            return;
        }
        if ("volcengine".equals(provider.protocol)) {
            if (!notBlank(provider.model) || isOpenAiDefault(provider.model)) {
                provider.model = VOLCENGINE_MODEL;
            }
            if (!notBlank(provider.baseUrl) || provider.baseUrl.contains("api.openai.com")) {
                provider.baseUrl = VOLCENGINE_BASE;
            }
        } else if ("openai".equals(provider.protocol)) {
            if (!notBlank(provider.model) || isVolcengineModel(provider.model)) {
                provider.model = OPENAI_MODEL;
            }
            if (!notBlank(provider.baseUrl) || provider.baseUrl.contains("volces.com")) {
                provider.baseUrl = OPENAI_BASE;
            }
        } else if ("mock".equals(provider.protocol)) {
            provider.model = "mock-stylize-v1";
            provider.baseUrl = "";
        }
        if (config != null) {
            config.model = provider.model;
            config.baseUrl = provider.baseUrl;
            if (provider.apiKey != null && !provider.apiKey.isBlank()) {
                config.apiKey = provider.apiKey;
            }
        }
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean isOpenAiDefault(String model) {
        String value = model.trim().toLowerCase();
        return value.equals("mock-stylize-v1") || value.startsWith("gpt-image");
    }

    private static boolean isVolcengineModel(String model) {
        return model.trim().toLowerCase().startsWith("doubao-");
    }

    private static String normalizeProtocol(String protocol) {
        if (protocol == null) {
            return "";
        }
        String value = protocol.trim().toLowerCase();
        if (HttpAiImageClient.isVolcengine(value)) {
            return "volcengine";
        }
        return value;
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String mask(String key) {
        if (key == null || key.isBlank()) {
            return "";
        }
        if (key.length() <= 8) {
            return "********";
        }
        return key.substring(0, 4) + "********" + key.substring(key.length() - 4);
    }
}