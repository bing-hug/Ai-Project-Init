package com.aiproject.init.service.poster;

import com.aiproject.init.service.common.BizException;
import com.aiproject.init.service.event.EventDoc;
import com.aiproject.init.service.event.EventService;
import com.aiproject.init.service.file.FileStore;
import com.aiproject.init.service.settings.SettingsDoc;
import com.aiproject.init.service.settings.SettingsService;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 打卡海报：一次请求完成 存原图 → AI 风格化 → 满幅出图 → 落盘 → 返回成品。
 * 成品只保留 AI 画面，不套模板框、不写底部文案。
 */
@Service
public class PosterService {

    private final PosterRepo repo;
    private final PosterTemplateRepo templateRepo;
    private final EventService eventService;
    private final FileStore fileStore;
    private final ImageComposer composer;
    private final MockAiImageClient mockClient;
    private final HttpAiImageClient httpClient;
    private final TemplateArtwork artwork;
    private final SettingsService settings;
    private final Clock clock;

    public PosterService(PosterRepo repo, PosterTemplateRepo templateRepo, EventService eventService,
            FileStore fileStore, ImageComposer composer, MockAiImageClient mockClient,
            HttpAiImageClient httpClient, TemplateArtwork artwork, SettingsService settings, Clock clock) {
        this.repo = repo;
        this.templateRepo = templateRepo;
        this.eventService = eventService;
        this.fileStore = fileStore;
        this.composer = composer;
        this.mockClient = mockClient;
        this.httpClient = httpClient;
        this.artwork = artwork;
        this.settings = settings;
        this.clock = clock;
    }

    public List<Map<String, Object>> templateList(boolean onlyEnabled) {
        List<PosterTemplateDoc> docs = onlyEnabled
                ? templateRepo.findByEnabledTrueOrderBySortAsc()
                : templateRepo.findAllByOrderBySortAsc();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PosterTemplateDoc doc : docs) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", doc.id);
            row.put("name", doc.name);
            row.put("styleKey", doc.styleKey);
            row.put("prompt", doc.prompt);
            row.put("thumbUrl", doc.thumbPath == null ? null : "/xuankeApi?cmd=file&mode=image&id=" + doc.thumbPath);
            row.put("backgroundUrl", doc.backgroundPath == null ? null
                    : "/xuankeApi?cmd=file&mode=image&id=" + doc.backgroundPath);
            row.put("enabled", doc.enabled);
            row.put("sort", doc.sort);
            rows.add(row);
        }
        return rows;
    }

    public Map<String, Object> create(String eventId, String templateId, MultipartFile file) {
        EventDoc event = eventService.mustFind(eventId);
        if (EventService.STATUS_ENDED.equals(eventService.statusOf(event))) {
            throw BizException.badRequest("活动已结束，打卡已关闭");
        }
        PosterTemplateDoc template = templateRepo.findById(templateId)
                .orElseThrow(() -> BizException.notFound("模板不存在"));
        if (file == null || file.isEmpty()) {
            throw BizException.badRequest("请先拍照或选择一张图片");
        }
        byte[] source;
        try {
            source = file.getBytes();
        } catch (Exception ex) {
            throw BizException.badRequest("图片读取失败，请重新选择");
        }
        String ext = FileStore.extensionOf(file.getOriginalFilename(), "jpg");
        String photoId = fileStore.save("photo", source, ext);

        // 先落原图记录：即使 AI 失败，后台“原图”里也能看到这张照片
        PosterDoc doc = new PosterDoc();
        doc.eventId = eventId;
        doc.kind = PosterDoc.KIND_PHOTO;
        doc.publicId = photoId;
        doc.photoPath = photoId;
        doc.resultPath = photoId;
        doc.templateId = template.id;
        doc.fullBleed = true;
        doc.aiPrompt = template.prompt;
        doc.aiStyleKey = template.styleKey;
        doc.aiTemplateName = template.name;
        doc.createdAt = clock.instant();
        repo.save(doc);

        byte[] styled = stylizeWithRetry(source, template.styleKey, template.prompt);
        byte[] result = composer.composePoster(styled);
        String resultId = fileStore.save("poster", result, "jpg");

        // 出图成功后再升级为成品记录，原图与海报共用同一条记录
        doc.kind = PosterDoc.KIND_POSTER;
        doc.publicId = resultId;
        doc.resultPath = resultId;
        repo.save(doc);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("posterId", doc.id);
        data.put("posterUrl", "/xuankeApi?cmd=file&mode=image&id=" + resultId);
        data.put("photoUrl", "/xuankeApi?cmd=file&mode=image&id=" + photoId);
        return data;
    }

    public Map<String, Object> groupCreate(String eventId) {
        EventDoc event = eventService.mustFind(eventId);
        // 大合照用本场全部个人成品海报，不再二次调用 AI：
        // 每个人已经在自己的模板里完成风格化，重绘只会把脸再改一次。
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
        data.put("url", "/xuankeApi?cmd=file&mode=image&id=" + resultId);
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
            row.put("url", "/xuankeApi?cmd=file&mode=image&id=" + doc.publicId);
            row.put("photoUrl", doc.photoPath == null ? null
                    : "/xuankeApi?cmd=file&mode=image&id=" + doc.photoPath);
            row.put("templateId", doc.templateId);
            row.put("createdAt", doc.createdAt == null ? null : doc.createdAt.toString());

            String prompt = doc.aiPrompt;
            String styleKey = doc.aiStyleKey;
            String templateName = doc.aiTemplateName;
            if (doc.templateId != null && prompt == null) {
                PosterTemplateDoc template = templateRepo.findById(doc.templateId).orElse(null);
                if (template != null) {
                    prompt = template.prompt;
                    styleKey = template.styleKey;
                    templateName = template.name;
                }
            }
            Map<String, Object> aiInput = null;
            if (doc.photoPath != null && prompt != null) {
                String imageUrl = eventService.publicUrl(
                        "/xuankeApi?cmd=file&mode=image&id=" + doc.photoPath);
                aiInput = new LinkedHashMap<>();
                aiInput.put("prompt", prompt);
                aiInput.put("image", imageUrl);
                aiInput.put("styleKey", styleKey);
                aiInput.put("template", templateName);
                row.put("sourceImageUrl", imageUrl);
            }
            row.put("aiInput", aiInput);
            rows.add(row);
        }
        return rows;
    }

    public void delete(String posterId) {
        PosterDoc doc = repo.findById(posterId).orElseThrow(() -> BizException.notFound("记录不存在"));
        fileStore.delete(doc.resultPath);
        if (doc.photoPath != null && !doc.photoPath.equals(doc.resultPath)) {
            fileStore.delete(doc.photoPath);
        }
        repo.delete(doc);
    }

    public Map<String, Object> templateSave(Map<String, Object> body) {
        String id = body.get("id") == null ? null : String.valueOf(body.get("id"));
        PosterTemplateDoc doc = id == null || id.isBlank()
                ? new PosterTemplateDoc()
                : templateRepo.findById(id).orElseThrow(() -> BizException.notFound("模板不存在"));
        doc.name = str(body.get("name"), doc.name);
        doc.styleKey = str(body.get("styleKey"), doc.styleKey);
        doc.prompt = str(body.get("prompt"), doc.prompt);
        doc.enabled = body.get("enabled") instanceof Boolean b ? b : doc.enabled;
        if (body.get("sort") instanceof Number n) {
            doc.sort = n.intValue();
        }
        if (doc.overlay == null) {
            doc.overlay = new PosterTemplateDoc.Overlay(90, 230, 900, 980);
        }
        if (doc.name == null || doc.name.isBlank()) {
            throw BizException.badRequest("请填写模板名称");
        }
        if (doc.styleKey == null || doc.styleKey.isBlank()) {
            throw BizException.badRequest("请填写风格标识");
        }
        if (doc.backgroundPath == null || doc.backgroundPath.isBlank()) {
            doc.backgroundPath = fileStore.save("template",
                    artwork.render(doc.name, doc.styleKey, 1080, 1440), "png");
        }
        if (doc.thumbPath == null || doc.thumbPath.isBlank()) {
            doc.thumbPath = fileStore.save("template",
                    artwork.render(doc.name, doc.styleKey, 270, 360), "jpg");
        }
        templateRepo.save(doc);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", doc.id);
        return data;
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
    private byte[] stylizeWithRetry(byte[] source, String styleKey, String prompt) {
        AiImageClient client = client();
        try {
            return client.stylize(source, styleKey, prompt);
        } catch (AiImageException first) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw first;
            }
            return client.stylize(source, styleKey, prompt);
        }
    }

    private static String str(Object value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String text = String.valueOf(value);
        return text.isBlank() ? fallback : text;
    }
}

