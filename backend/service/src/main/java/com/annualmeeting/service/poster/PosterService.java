package com.annualmeeting.service.poster;

import com.annualmeeting.service.common.BizException;
import com.annualmeeting.service.event.EventDoc;
import com.annualmeeting.service.event.EventService;
import com.annualmeeting.service.file.FileStore;
import com.annualmeeting.service.kiosk.KioskAssetDoc;
import com.annualmeeting.service.kiosk.KioskAssetService;
import com.annualmeeting.service.settings.SettingsDoc;
import com.annualmeeting.service.settings.SettingsService;
import com.mongodb.client.result.UpdateResult;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 打卡海报：先选服装与背景，再拍照；一次请求完成 存原图 → 多图 AI → 满幅出图 → 落盘。
 * 成品只保留 AI 画面，不套模板框、不写底部文案。
 */
@Service
public class PosterService {

    private final PosterRepo repo;
    private final MongoTemplate mongo;
    private final EventService eventService;
    private final FileStore fileStore;
    private final ImageComposer composer;
    private final MockAiImageClient mockClient;
    private final HttpAiImageClient httpClient;
    private final KioskAssetService assets;
    private final SettingsService settings;
    private final Clock clock;

    /** 后台审计预览用；真实请求体里是完整 base64，不落库也不在界面展开。 */
    private static final String BASE64_PREVIEW = "data:image/jpeg;base64,<已内嵌>";

    /** 一体机海报的认领凭证有效期；过期后仍可在「全部」里查看。 */
    private static final Duration CLAIM_TTL = Duration.ofHours(2);

    private static final SecureRandom CLAIM_RANDOM = new SecureRandom();

    public PosterService(PosterRepo repo, MongoTemplate mongo, EventService eventService,
            FileStore fileStore, ImageComposer composer, MockAiImageClient mockClient,
            HttpAiImageClient httpClient, KioskAssetService assets, SettingsService settings,
            Clock clock) {
        this.repo = repo;
        this.mongo = mongo;
        this.eventService = eventService;
        this.fileStore = fileStore;
        this.composer = composer;
        this.mockClient = mockClient;
        this.httpClient = httpClient;
        this.assets = assets;
        this.settings = settings;
        this.clock = clock;
    }

    public Map<String, Object> create(String eventId, String outfitId, String backgroundId,
            MultipartFile file, String openid) {
        EventDoc event = eventService.mustFind(eventId);
        if (EventService.STATUS_ENDED.equals(eventService.statusOf(event))) {
            throw BizException.badRequest("活动已结束，拍照已关闭");
        }
        KioskAssetDoc outfit = assets.require(outfitId, KioskAssetDoc.KIND_OUTFIT, "服装");
        KioskAssetDoc background = assets.require(backgroundId, KioskAssetDoc.KIND_BACKGROUND, "背景");
        if (file == null || file.isEmpty()) {
            throw BizException.badRequest("请先拍照或选择一张图片");
        }
        byte[] source;
        try {
            source = file.getBytes();
        } catch (Exception ex) {
            throw BizException.badRequest("图片读取失败，请重新选择");
        }
        byte[] outfitBytes = assets.imageOf(outfit, "服装");
        byte[] backgroundBytes = assets.imageOf(background, "背景");
        String prompt = buildPrompt(outfit, background);

        String ext = FileStore.extensionOf(file.getOriginalFilename(), "jpg");
        String photoId = fileStore.save("photo", source, ext);

        Instant now = clock.instant();
        String claimToken = null;

        // 先落原图记录：即使 AI 失败，后台“原图”里也能看到这张照片
        PosterDoc doc = new PosterDoc();
        doc.eventId = eventId;
        doc.kind = PosterDoc.KIND_PHOTO;
        doc.publicId = photoId;
        doc.photoPath = photoId;
        doc.resultPath = photoId;
        doc.openids = initialOpenids(openid);
        doc.outfitId = outfit.id;
        doc.backgroundId = background.id;
        doc.outfitName = outfit.name;
        doc.backgroundName = background.name;
        doc.fullBleed = true;
        doc.aiPrompt = prompt;
        doc.createdAt = now;
        if (doc.openids.isEmpty()) {
            // 一体机匿名生成：签发认领凭证，扫码进列表后可绑定到微信（可多人认领）
            claimToken = newClaimToken();
            doc.claimTokenHash = sha256Hex(claimToken);
            doc.claimExpiresAt = now.plus(CLAIM_TTL);
        }
        repo.save(doc);

        byte[] styled = stylizeWithRetry(source, List.of(outfitBytes, backgroundBytes), prompt);
        byte[] result = composer.composePoster(styled);
        String resultId = fileStore.save("poster", result, "jpg");

        // 出图成功后再升级为成品记录，原图与海报共用同一条记录
        doc.kind = PosterDoc.KIND_POSTER;
        doc.publicId = resultId;
        doc.resultPath = resultId;
        repo.save(doc);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("posterId", doc.id);
        data.put("posterUrl", KioskAssetService.IMAGE_URL_PREFIX + resultId);
        data.put("photoUrl", KioskAssetService.IMAGE_URL_PREFIX + photoId);
        data.put("outfitName", outfit.name);
        data.put("backgroundName", background.name);
        if (claimToken != null) {
            data.put("claimToken", claimToken);
        }
        return data;
    }

    /**
     * 图 1 打卡照、图 2 服装、图 3 背景。人数严格跟随图 1，避免单人照被扩成多人。
     */
    private String buildPrompt(KioskAssetDoc outfit, KioskAssetDoc background) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("图1是原始打卡照，图2只是服装参考，图3只是场景参考。")
                .append("先准确数清图1中的人数：图1有几个人，成图就只能有几个人，人数必须严格一致，一个不多、一个不少。")
                .append("若图1只有一个人，成图中必须且只能出现这一个人；禁止出现第二个人、分身、镜像、倒影、重复人影、背景路人或虚化人群。")
                .append("若图1有多个人，逐人保留，禁止遗漏、增加、合并、复制或替换任何人物；")
                .append("保持每个人的相对位置、站位、视线、动作、间距以及自然的遮挡关系，不要删除或裁掉边缘人物。")
                .append("图2、图3只提供服装和场景，不包含可识别人物；禁止把图2中的衣架、人形模特或任何形状生成成人物。")
                .append("逐人保留脸型、五官、发型、表情、肤色、身份特征和身体比例，")
                .append("做自然、克制的高级美化，改善肤色与精神状态，但保留真实皮肤纹理和年龄特征，禁止换脸、网红脸、塑料皮和过度磨皮。")
                .append("将图2中的服装款式、颜色、材质与细节自然应用到图1中的人物身上，")
                .append("根据人物身形和姿态调整贴合、褶皱与遮挡，保持服装高级、完整、真实。")
                .append("将整体环境替换为图3中的场景、光线与色调，")
                .append("让人物与背景的空间透视、光源方向、接触阴影和色温一致。");
        if (outfit.prompt != null && !outfit.prompt.isBlank()) {
            prompt.append("服装要求：").append(outfit.prompt.trim()).append("。");
        }
        if (background.prompt != null && !background.prompt.isBlank()) {
            prompt.append("背景要求：").append(background.prompt.trim()).append("。");
        }
        prompt.append("整体定位为高端校友年会官方摄影与现代时尚编辑大片，")
                .append("画面精致、克制、有仪式感，布光专业，肤色自然，服装材质细腻，")
                .append("背景层次清晰但不抢人物，色彩统一并带适度香槟金与酒红的高级氛围。")
                .append("保持图1的原始画幅方向，不要强制改成竖版：单人照保持单人构图，")
                .append("合影保持完整群像构图；人物头部、服装和边缘完整，四周保留安全空间，")
                .append("不切头、不切脚、不裁掉任何人物。")
                .append("只输出一张高分辨率、无文字、无边框、无标志、无水印的精致年会海报。");
        return prompt.toString();
    }

    public Map<String, Object> groupCreate(String eventId) {
        EventDoc event = eventService.mustFind(eventId);
        // 大合照用本场全部个人成品海报，不再二次调用 AI：
        // 每个人已经按自己的服装与背景完成重绘，重绘只会把脸再改一次。
        List<PosterDoc> posters = repo.findByEventIdOrderByCreatedAtAsc(eventId).stream()
                .filter(doc -> PosterDoc.KIND_POSTER.equals(doc.kind) && doc.resultPath != null)
                .toList();
        if (posters.isEmpty()) {
            throw BizException.badRequest("本场还没有成品海报");
        }
        List<byte[]> bytes = new ArrayList<>();
        for (PosterDoc doc : posters) {
            Optional<byte[]> content = fileStore.tryRead(doc.resultPath);
            content.ifPresent(bytes::add);
        }
        if (bytes.isEmpty()) {
            throw BizException.badRequest("本场还没有成品海报");
        }

        byte[] result = composer.composeHeart(bytes);
        String resultId = fileStore.save("poster", result, "jpg");

        PosterDoc doc = new PosterDoc();
        doc.eventId = eventId;
        doc.kind = PosterDoc.KIND_GROUP;
        doc.publicId = resultId;
        doc.resultPath = resultId;
        doc.createdAt = clock.instant();
        repo.save(doc);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("groupId", doc.id);
        data.put("url", KioskAssetService.IMAGE_URL_PREFIX + resultId);
        data.put("count", bytes.size());
        return data;
    }

    public List<Map<String, Object>> list(String eventId, String kind) {
        eventService.mustFind(eventId);
        List<PosterDoc> docs;
        if (kind == null || kind.isBlank()) {
            docs = repo.findByEventIdOrderByCreatedAtDesc(eventId);
        } else if (PosterDoc.KIND_PHOTO.equalsIgnoreCase(kind)) {
            // 原图页显示所有带原图的记录：出图失败时也能追溯到上传的照片
            docs = repo.findByEventIdOrderByCreatedAtDesc(eventId).stream()
                    .filter(doc -> doc.photoPath != null)
                    .toList();
        } else {
            docs = repo.findByEventIdAndKindOrderByCreatedAtDesc(eventId, kind.toUpperCase());
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PosterDoc doc : docs) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", doc.id);
            row.put("kind", doc.kind);
            row.put("url", KioskAssetService.IMAGE_URL_PREFIX + doc.publicId);
            row.put("photoUrl", doc.photoPath == null ? null
                    : KioskAssetService.IMAGE_URL_PREFIX + doc.photoPath);
            row.put("outfitId", doc.outfitId);
            row.put("backgroundId", doc.backgroundId);
            row.put("outfitName", doc.outfitName);
            row.put("backgroundName", doc.backgroundName);
            row.put("createdAt", doc.createdAt == null ? null : doc.createdAt.toString());

            Map<String, Object> aiInput = null;
            if (doc.photoPath != null) {
                String imageUrl = eventService.publicUrl(
                        KioskAssetService.IMAGE_URL_PREFIX + doc.photoPath);
                aiInput = new LinkedHashMap<>();
                aiInput.put("prompt", doc.aiPrompt);
                aiInput.put("imageEncoding", "base64");
                aiInput.put("image", BASE64_PREVIEW);
                aiInput.put("outfit", doc.outfitName);
                aiInput.put("background", doc.backgroundName);
                KioskAssetDoc outfit = assets.find(doc.outfitId);
                if (outfit != null && outfit.imagePath != null) {
                    aiInput.put("outfitImage", eventService.publicUrl(
                            KioskAssetService.IMAGE_URL_PREFIX + outfit.imagePath));
                    aiInput.put("outfitImagePayload", BASE64_PREVIEW);
                }
                KioskAssetDoc background = assets.find(doc.backgroundId);
                if (background != null && background.imagePath != null) {
                    aiInput.put("backgroundImage", eventService.publicUrl(
                            KioskAssetService.IMAGE_URL_PREFIX + background.imagePath));
                    aiInput.put("backgroundImagePayload", BASE64_PREVIEW);
                }
                row.put("sourceImageUrl", imageUrl);
            }
            row.put("aiInput", aiInput);
            rows.add(row);
        }
        return rows;
    }

    /**
     * 手机端海报列表：all=本场全部成品海报（公开），mine=当前微信的成品海报。
     * 只返回 KIND_POSTER，原图与失败记录不进列表。
     */
    public Map<String, Object> gallery(String eventId, String scope, int page, int size,
            String openid) {
        EventDoc event = eventService.mustFind(eventId);
        boolean mine = "mine".equalsIgnoreCase(scope);
        if (mine && isBlank(openid)) {
            throw BizException.unauthorized("请先完成微信授权");
        }
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 30);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<PosterDoc> result = mine
                ? repo.findByEventIdAndOpenidsContainingAndKind(eventId, openid,
                        PosterDoc.KIND_POSTER, pageable)
                : repo.findByEventIdAndKind(eventId, PosterDoc.KIND_POSTER, pageable);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (PosterDoc doc : result.getContent()) {
            boolean self = owns(doc, openid);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", doc.id);
            row.put("url", KioskAssetService.IMAGE_URL_PREFIX + doc.publicId);
            // 「全部」不暴露别人的原图；只有自己的海报才带回 photoUrl
            row.put("photoUrl", (mine || self) && doc.photoPath != null
                    ? KioskAssetService.IMAGE_URL_PREFIX + doc.photoPath
                    : null);
            row.put("outfitName", doc.outfitName);
            row.put("backgroundName", doc.backgroundName);
            row.put("createdAt", doc.createdAt == null ? null : doc.createdAt.toString());
            row.put("mine", self);
            rows.add(row);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("eventId", event.id);
        data.put("eventName", event.name);
        data.put("page", safePage);
        data.put("size", safeSize);
        data.put("total", result.getTotalElements());
        data.put("hasMore", result.hasNext());
        data.put("list", rows);
        return data;
    }

    /**
     * 认领一体机海报：同一张海报可以被多人认领，每个人都会出现在自己的「个人」列表。
     * 凭证在有效期内可重复使用；$addToSet 保证同一个人重复扫码只记一次。
     */
    public Map<String, Object> claim(String posterId, String claimToken, String openid) {
        if (isBlank(openid)) {
            throw BizException.unauthorized("请先完成微信授权");
        }
        if (isBlank(claimToken)) {
            throw BizException.badRequest("认领凭证无效");
        }
        PosterDoc doc = repo.findById(posterId)
                .orElseThrow(() -> BizException.notFound("海报不存在"));
        if (!PosterDoc.KIND_POSTER.equals(doc.kind)) {
            throw BizException.badRequest("海报还没生成完成");
        }
        if (owns(doc, openid)) {
            return Map.of("claimed", true);
        }
        if (doc.claimTokenHash == null || doc.claimExpiresAt == null
                || doc.claimExpiresAt.isBefore(clock.instant())) {
            throw BizException.badRequest("认领凭证已过期，可在全部海报中查看");
        }
        if (!doc.claimTokenHash.equals(sha256Hex(claimToken))) {
            throw BizException.badRequest("认领凭证无效");
        }

        Query query = Query.query(Criteria.where("_id").is(posterId)
                .and("claimTokenHash").is(doc.claimTokenHash)
                .and("claimExpiresAt").gt(clock.instant()));
        Update update = new Update().addToSet("openids", openid);
        UpdateResult result = mongo.updateFirst(query, update, PosterDoc.class);
        if (result.getModifiedCount() > 0) {
            return Map.of("claimed", true);
        }

        PosterDoc latest = repo.findById(posterId).orElse(null);
        if (latest != null && owns(latest, openid)) {
            return Map.of("claimed", true);
        }
        throw BizException.badRequest("认领失败，凭证已过期");
    }

    public void delete(String posterId) {
        PosterDoc doc = repo.findById(posterId).orElseThrow(() -> BizException.notFound("记录不存在"));
        fileStore.delete(doc.resultPath);
        if (doc.photoPath != null && !doc.photoPath.equals(doc.resultPath)) {
            fileStore.delete(doc.photoPath);
        }
        repo.delete(doc);
    }

    private AiImageClient client() {
        SettingsDoc.AiConfig config = settings.internal().aiConfig;
        if (config.provider == null || config.provider.isBlank()
                || "mock".equalsIgnoreCase(config.provider)) {
            return mockClient;
        }
        if (settings.effectiveApiKey().isBlank()) {
            throw BizException.badRequest("AI 服务未配置 API Key，请在系统设置中填写");
        }
        return httpClient;
    }

    /**
     * 方舟偶发把正常照片判成“图片格式不支持”，隔一秒重试一次即可恢复；
     * 只对 AI 出图异常重试，配置类错误照常直接抛出。
     */
    private byte[] stylizeWithRetry(byte[] source, List<byte[]> references, String prompt) {
        AiImageClient client = client();
        try {
            return client.stylize(source, references, prompt);
        } catch (AiImageException first) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw first;
            }
            return client.stylize(source, references, prompt);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean owns(PosterDoc doc, String openid) {
        return !isBlank(openid) && doc.openids != null && doc.openids.contains(openid);
    }

    private static List<String> initialOpenids(String openid) {
        String value = normalizeOpenid(openid);
        return value == null ? new ArrayList<>() : new ArrayList<>(List.of(value));
    }

    private static String normalizeOpenid(String openid) {
        return isBlank(openid) ? null : openid.trim();
    }

    private static String newClaimToken() {
        byte[] bytes = new byte[24];
        CLAIM_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 不可用", ex);
        }
    }
}
