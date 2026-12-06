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
 * 微信公众号静默授权与来访会话；openid 只在服务端用于预约、海报归属与查重。
 *
 * <p>scene 决定授权完成后回到哪个页面：booking 预约、photo 手机拍照、gallery 海报列表；
 * 一体机不经过这里，直接用匿名接口。
 */
@Service
public class WeChatService {

    private static final String SCENE_BOOKING = "booking";
    private static final String SCENE_PHOTO = "photo";
    private static final String SCENE_GALLERY = "gallery";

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

    /**
     * 生成微信网页授权地址。scene/tab/posterId/claim 会随回调原样带回，
     * 用于回跳到拍照页或海报列表，并在列表页完成一体机海报认领。
     */
    public Map<String, String> oauthUrl(String eventId, String scene, String tab,
            String posterId, String claim) {
        eventService.mustFind(eventId);
        String safeScene = normalizeScene(scene);
        String safeTab = normalizeTab(tab);
        if (props.mockEnabled()) {
            String mockOpenid = props.mockOpenid() == null || props.mockOpenid().isBlank()
                    ? "local-development-openid" : props.mockOpenid();
            String visitorToken = jwt.issueVisitor(mockOpenid);
            return Map.of("url", frontendRedirect(eventId, safeScene, safeTab,
                    posterId, claim, visitorToken));
        }
        if (isBlank(props.appId()) || isBlank(props.appSecret())) {
            throw BizException.badRequest("微信授权尚未配置，请联系管理员");
        }
        String callback = trimTrailingSlash(props.apiPublicBaseUrl())
                + "/annual-meetings?cmd=wechat&mode=callback&eventId=" + encode(eventId)
                + "&scene=" + encode(safeScene)
                + "&tab=" + encode(safeTab)
                + queryIfPresent("posterId", posterId)
                + queryIfPresent("claim", claim);
        String url = "https://open.weixin.qq.com/connect/oauth2/authorize?appid=" + encode(props.appId())
                + "&redirect_uri=" + encode(callback)
                + "&response_type=code&scope=snsapi_base&state=" + encode(eventId) + "#wechat_redirect";
        return Map.of("url", url);
    }

    public ResponseEntity<Void> callback(String eventId, String code, String scene, String tab,
            String posterId, String claim) {
        eventService.mustFind(eventId);
        if (isBlank(code)) {
            throw BizException.badRequest("微信授权缺少授权码");
        }
        String openid = exchangeOpenid(code);
        String visitorToken = jwt.issueVisitor(openid);
        String target = frontendRedirect(eventId, normalizeScene(scene), normalizeTab(tab),
                posterId, claim, visitorToken);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(target))
                .build();
    }

    public String requireOpenid(String visitorToken) {
        if (isBlank(visitorToken)) {
            throw BizException.unauthorized("请先完成微信授权");
        }
        return jwt.parseVisitor(visitorToken);
    }

    /** 手机端带 visitorToken；一体机没有 token，返回 null。 */
    public String optionalOpenid(String visitorToken) {
        return isBlank(visitorToken) ? null : jwt.parseVisitor(visitorToken);
    }

    /**
     * 海报列表「全部」是公开的：带了过期或非法 token 时按匿名处理，
     * 不能因为 URL 里残留旧 token 让整页打不开；「个人」会在服务层要求登录。
     */
    public String openidOrNull(String visitorToken) {
        if (isBlank(visitorToken)) {
            return null;
        }
        try {
            return jwt.parseVisitor(visitorToken);
        } catch (RuntimeException ex) {
            return null;
        }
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
                throw BizException.unauthorized("微信授权失败，请重新进入页面");
            }
            return openid;
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            throw BizException.unauthorized("微信授权连接失败，请稍后重试");
        }
    }

    private String frontendRedirect(String eventId, String scene, String tab, String posterId,
            String claim, String visitorToken) {
        String base = trimTrailingSlash(appProps.publicBaseUrl());
        if (SCENE_PHOTO.equals(scene)) {
            return base + "/#/kiosk/photo?eventId=" + encode(eventId)
                    + "&mode=mobile&visitorToken=" + encode(visitorToken);
        }
        if (SCENE_GALLERY.equals(scene)) {
            return base + "/#/gallery?eventId=" + encode(eventId)
                    + "&tab=" + encode(tab)
                    + "&visitorToken=" + encode(visitorToken)
                    + queryIfPresent("posterId", posterId)
                    + queryIfPresent("claim", claim);
        }
        return base + "/#/booking?eventId=" + encode(eventId)
                + "&visitorToken=" + encode(visitorToken);
    }

    private String queryIfPresent(String name, String value) {
        return isBlank(value) ? "" : "&" + name + "=" + encode(value);
    }

    private String normalizeScene(String scene) {
        if (SCENE_PHOTO.equals(scene)) {
            return SCENE_PHOTO;
        }
        if (SCENE_GALLERY.equals(scene)) {
            return SCENE_GALLERY;
        }
        return SCENE_BOOKING;
    }

    private String normalizeTab(String tab) {
        return "mine".equalsIgnoreCase(tab) ? "mine" : "all";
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
