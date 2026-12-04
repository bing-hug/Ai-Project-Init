package com.aiproject.init.service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 应用级配置：令牌密钥、存储根目录、对外访问地址、种子密码。
 */
@ConfigurationProperties(prefix = "app")
public record AppProps(
        String jwtSecret,
        int tokenTtlHours,
        String storageRoot,
        String publicBaseUrl,
        String seedPassword
) {
}
