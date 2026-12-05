package com.annualmeeting.service.auth;

import com.annualmeeting.service.common.BizException;
import com.annualmeeting.service.config.AppProps;
import com.annualmeeting.service.config.WeChatProps;
import com.annualmeeting.service.event.EventService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/**
 * 微信公众号静默授权与来访会话；openid 只在服务端用于预约查重。
 */
@Service
public class WeChatService {

    private final WeChatProps props;
    private final AppProps appProps;
    private final JwtService jwt;
    private final EventService eventService;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public WeChatService(WeChatProps props, AppProps appProps, JwtService jwt, EventService eventService) {
        this.props = props;
        this.appProps = appProps;
        this.jwt = jwt;
        this.eventService = eventService;
    }

    public Map<String, String> oauthUrl(String eventId) {
        eventService.mustFind(eventId);
        if (props.mockEnabled()) {
            String mockOpenid = props.mockOpenid() == null || props.mockOpenid().isBlank()
                    ? "local-development-openid" : props.mockOpenid();
            return Map.of("url", frontendBookingUrl(eventId, jwt.issueVisitor(mockOpenid)));
        }
        if (isBlank(props.appId()) || isBlank(props.appSecret())) {
            throw BizException.badRequest("微信预约尚未配置，请联系管理员");
        }
        String callback = trimTrailingSlash(props.apiPublicBaseUrl())
                + "/annual-meetings?cmd=wechat&mode=callback&eventId=" + encode(eventId);
        String url = "https://open.weixin.qq.com/connect/oauth2/authorize?appid=" + encode(props.appId())
                + "&redirect_uri=" + encode(callback)
                + "&response_type=code&scope=snsapi_base&state=" + encode(eventId) + "#wechat_redirect";
        return Map.of("url", url);
    }

    public ResponseEntity<Void> callback(String eventId, String code) {
        eventService.mustFind(eventId);
        if (isBlank(code)) {
            throw BizException.badRequest("微信授权缺少授权码");
        }
        String openid = exchangeOpenid(code);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(frontendBookingUrl(eventId, jwt.issueVisitor(openid))))
                .build();
    }

    public String requireOpenid(String visitorToken) {
        if (isBlank(visitorToken)) {
            throw BizException.unauthorized("请先完成微信授权");
        }
        return jwt.parseVisitor(visitorToken);
    }

    private String exchangeOpenid(String code) {
        String url = "https://api.weixin.qq.com/sns/oauth2/access_token?appid=" + encode(props.appId())
                + "&secret=" + encode(props.appSecret()) + "&code=" + encode(code)
                + "&grant_type=authorization_code";
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = mapper.readTree(response.body());
            String openid = root.path("openid").asText("");
            if (response.statusCode() >= 300 || root.has("errcode") || openid.isBlank()) {
                throw BizException.unauthorized("微信授权失败，请重新进入预约页面");
            }
            return openid;
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            throw BizException.unauthorized("微信授权连接失败，请稍后重试");
        }
    }

    private String frontendBookingUrl(String eventId, String visitorToken) {
        return trimTrailingSlash(appProps.publicBaseUrl()) + "/#/booking?eventId=" + encode(eventId)
                + "&visitorToken=" + encode(visitorToken);
    }

    private String trimTrailingSlash(String value) {
        return value == null ? "" : value.replaceAll("/+$", "");
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
