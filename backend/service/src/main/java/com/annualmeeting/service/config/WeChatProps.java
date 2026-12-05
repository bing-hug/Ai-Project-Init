package com.annualmeeting.service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 微信公众号网页授权配置；模拟身份只允许在开发环境显式开启。
 */
@ConfigurationProperties(prefix = "app.wechat")
public record WeChatProps(
        String appId,
        String appSecret,
        boolean mockEnabled,
        String mockOpenid,
        String apiPublicBaseUrl
) {
}
