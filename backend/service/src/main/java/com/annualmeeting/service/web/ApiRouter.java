package com.annualmeeting.service.web;

import com.annualmeeting.contract.health.IHealthFacade;
import com.annualmeeting.service.auth.AdminManageService;
import com.annualmeeting.service.auth.AuthInterceptor;
import com.annualmeeting.service.auth.AuthService;
import com.annualmeeting.service.auth.JwtService.AuthUser;
import com.annualmeeting.service.auth.WeChatService;
import com.annualmeeting.service.booking.BookingService;
import com.annualmeeting.service.common.BizException;
import com.annualmeeting.service.event.EventDoc;
import com.annualmeeting.service.event.EventService;
import com.annualmeeting.service.file.FileStore;
import com.annualmeeting.service.kiosk.KioskAssetService;
import com.annualmeeting.service.poster.PosterService;
import com.annualmeeting.service.settings.SettingsService;
import com.annualmeeting.service.signin.SigninService;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import jakarta.servlet.http.HttpServletRequest;
import java.io.ByteArrayOutputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * 单入口分发：cmd 定业务域、mode 定动作。未知组合一律 404 信封。
 */
@Component
public class ApiRouter {

    private final IHealthFacade healthFacade;
    private final AuthService authService;
    private final AdminManageService adminManageService;
    private final EventService eventService;
    private final BookingService bookingService;
    private final SigninService signinService;
    private final PosterService posterService;
    private final KioskAssetService assetService;
    private final SettingsService settingsService;
    private final WeChatService weChatService;
    private final FileStore fileStore;

    public ApiRouter(IHealthFacade healthFacade, AuthService authService,
            AdminManageService adminManageService, EventService eventService,
            BookingService bookingService, SigninService signinService,
            PosterService posterService, KioskAssetService assetService,
            SettingsService settingsService, WeChatService weChatService, FileStore fileStore) {
        this.healthFacade = healthFacade;
        this.authService = authService;
        this.adminManageService = adminManageService;
        this.eventService = eventService;
        this.bookingService = bookingService;
        this.signinService = signinService;
        this.posterService = posterService;
        this.assetService = assetService;
        this.settingsService = settingsService;
        this.weChatService = weChatService;
        this.fileStore = fileStore;
    }

    public Object dispatch(String cmd, String mode, Map<String, String> params,
            Map<String, Object> body, MultipartFile file, HttpServletRequest request) {
        ApiCall call = new ApiCall(params, body, file, request);
        String key = (cmd == null ? "" : cmd) + "." + (mode == null ? "" : mode);
        return switch (key) {
            case "system.health" -> healthFacade.health();
            case "auth.login" -> authService.login(call.text("username"), call.text("password"));
            case "auth.me" -> authService.me(call.authUser());
            case "auth.changePassword" -> {
                authService.changePassword(call.authUser(), call.text("oldPassword"), call.text("newPassword"));
                yield Map.of("changed", true);
            }
            case "auth.logout" -> Map.of("ok", true);

            case "event.list" -> eventService.list();
            case "event.detail" -> eventService.detail(call.text("eventId"));
            case "event.create" -> eventService.create(call.body());
            case "event.update" -> eventService.update(call.body());
            case "event.bookingQr" -> bookingQr(call.text("eventId"));
            case "event.photoQr" -> photoQr(call.text("eventId"));

            case "wechat.oauthUrl" -> weChatService.oauthUrl(call.text("eventId"),
                    call.text("scene"), call.text("tab"), call.text("posterId"), call.text("claim"));
            case "wechat.callback" -> weChatService.callback(call.text("eventId"), call.text("code"),
                    call.text("scene"), call.text("tab"), call.text("posterId"), call.text("claim"));

            case "booking.current" -> {
                String token = call.text("visitorToken");
                yield bookingService.current(call.text("eventId"),
                        token == null || token.isBlank() ? null : weChatService.requireOpenid(token));
            }
            case "booking.create" -> bookingService.create(call.body(),
                    weChatService.requireOpenid(call.text("visitorToken")));
            case "booking.list" -> bookingService.list(call.text("eventId"), call.text("keyword"),
                    call.text("signed"), call.intValue("page", 1), call.intValue("size", 20));
            case "booking.detail" -> bookingService.detail(call.text("bookingId"));
            case "booking.remove" -> {
                bookingService.remove(call.text("bookingId"));
                yield Map.of("removed", true);
            }
            case "booking.export" -> exportBookings(call.text("eventId"));

            case "signin.scan" -> signinService.scan(call.text("code"), call.text("eventId"));

            case "poster.assetList" -> assetService.list(call.text("kind"),
                    !call.bool("all", false));
            case "poster.assetSave" -> assetService.save(
                    call.fields("id", "kind", "name", "prompt", "enabled", "sort"), file);
            case "poster.assetDelete" -> {
                assetService.delete(call.text("id"));
                yield Map.of("removed", true);
            }
            case "poster.create" -> posterService.create(call.text("eventId"), call.text("outfitId"),
                    call.text("backgroundId"), file,
                    weChatService.optionalOpenid(call.text("visitorToken")));
            case "poster.gallery" -> posterService.gallery(call.text("eventId"), call.text("scope"),
                    call.intValue("page", 1), call.intValue("size", 20),
                    weChatService.openidOrNull(call.text("visitorToken")));
            case "poster.claim" -> posterService.claim(call.text("posterId"), call.text("claim"),
                    weChatService.requireOpenid(call.text("visitorToken")));
            case "poster.groupCreate" -> posterService.groupCreate(call.text("eventId"));
            case "poster.list" -> posterService.list(call.text("eventId"), call.text("kind"));
            case "poster.delete" -> {
                posterService.delete(call.text("posterId"));
                yield Map.of("removed", true);
            }
            case "poster.configGet" -> settingsService.get();
            case "poster.configSave" -> settingsService.save(call.text("provider"), call.text("model"),
                    call.text("apiKey"), call.text("baseUrl"));
            case "poster.providerSave" -> settingsService.saveProvider(call.body());
            case "poster.providerActivate" -> settingsService.activateProvider(call.text("providerId"));
            case "poster.providerDelete" -> {
                settingsService.deleteProvider(call.text("providerId"));
                yield Map.of("removed", true);
            }

            case "file.image" -> image(call.text("id"));

            case "admin.list" -> adminManageService.list();
            case "admin.create" -> adminManageService.create(call.text("username"), call.text("password"),
                    call.text("role"));
            case "admin.updateRole" -> adminManageService.updateRole(call.text("id"), call.text("role"));
            case "admin.resetPassword" -> {
                adminManageService.resetPassword(call.text("id"), call.text("newPassword"));
                yield Map.of("ok", true);
            }
            case "admin.setEnabled" -> adminManageService.setEnabled(call.text("id"),
                    call.bool("enabled", true));

            default -> throw BizException.notFound("接口不存在: " + key);
        };
    }

    private Object image(String publicId) {
        FileStore.StoredFile stored = fileStore.load(publicId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(stored.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=604800, immutable")
                .body(stored.bytes());
    }

    private Object bookingQr(String eventId) {
        EventDoc event = eventService.mustFind(eventId);
        String content = eventService.publicUrl("/#/booking?eventId=" + event.id);
        return qrPng(content, "booking-" + event.id + ".png", "预约二维码生成失败");
    }

    /** 后台下载的拍照二维码：手机扫码进入 mobile 模式的拍照页，自动走微信授权。 */
    private Object photoQr(String eventId) {
        EventDoc event = eventService.mustFind(eventId);
        String content = eventService.publicUrl(
                "/#/kiosk/photo?eventId=" + event.id + "&mode=mobile");
        return qrPng(content, "photo-" + event.id + ".png", "拍照二维码生成失败");
    }

    private Object qrPng(String content, String filename, String errorMessage) {
        try {
            Map<EncodeHintType, Object> hints = new LinkedHashMap<>();
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 2);
            var matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 720, 720, hints);
            BufferedImage image = new BufferedImage(720, 720, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < 720; y++) {
                for (int x = 0; x < 720; x++) {
                    image.setRGB(x, y, matrix.get(x, y) ? 0x000000 : 0xFFFFFF);
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + filename + "\"")
                    .body(out.toByteArray());
        } catch (Exception ex) {
            throw new IllegalStateException(errorMessage, ex);
        }
    }

    private Object exportBookings(String eventId) {
        byte[] bytes = bookingService.export(eventId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"bookings-" + eventId + ".xlsx\"")
                .body(bytes);
    }

    /**
     * 一次调用的入参：query + JSON body + 上传文件 + 登录人。
     */
    public static class ApiCall {

        private final Map<String, String> params;
        private final Map<String, Object> body;
        private final MultipartFile file;
        private final HttpServletRequest request;

        ApiCall(Map<String, String> params, Map<String, Object> body, MultipartFile file,
                HttpServletRequest request) {
            this.params = params == null ? Map.of() : params;
            this.body = body == null ? Map.of() : body;
            this.file = file;
            this.request = request;
        }

        public Map<String, Object> body() {
            return body;
        }

        /**
         * 合并 JSON body 与 query 参数；multipart 上传时字段只能走 query。
         */
        public Map<String, Object> fields(String... names) {
            Map<String, Object> merged = new LinkedHashMap<>(body);
            for (String name : names) {
                if (!merged.containsKey(name) && params.containsKey(name)) {
                    merged.put(name, params.get(name));
                }
            }
            return merged;
        }

        public String text(String name) {
            Object value = body.get(name);
            if (value == null) {
                value = params.get(name);
            }
            return value == null ? null : String.valueOf(value);
        }

        public int intValue(String name, int fallback) {
            String value = text(name);
            if (value == null || value.isBlank()) {
                return fallback;
            }
            try {
                return Integer.parseInt(value.trim());
            } catch (NumberFormatException ex) {
                return fallback;
            }
        }

        public boolean bool(String name, boolean fallback) {
            String value = text(name);
            return value == null ? fallback : Boolean.parseBoolean(value);
        }

        public AuthUser authUser() {
            Object value = request.getAttribute(AuthInterceptor.ATTR_USER);
            if (value instanceof AuthUser user) {
                return user;
            }
            throw BizException.unauthorized("请先登录");
        }
    }
}

