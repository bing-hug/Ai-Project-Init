package com.annualmeeting.service.kiosk;

import com.annualmeeting.service.common.BizException;
import com.annualmeeting.service.file.FileStore;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 打卡素材库：服装、背景分开管理，共用一套上下架与排序规则。
 */
@Service
public class KioskAssetService {

    public static final String IMAGE_URL_PREFIX = "/annual-meetings?cmd=file&mode=image&id=";

    private final KioskAssetRepo repo;
    private final FileStore fileStore;
    private final Clock clock;

    public KioskAssetService(KioskAssetRepo repo, FileStore fileStore, Clock clock) {
        this.repo = repo;
        this.fileStore = fileStore;
        this.clock = clock;
    }

    public List<Map<String, Object>> list(String kind, boolean onlyEnabled) {
        String normalized = KioskAssetDoc.normalizeKind(kind);
        if (kind != null && !kind.isBlank() && normalized == null) {
            throw BizException.badRequest("未知素材类型");
        }
        List<KioskAssetDoc> docs;
        if (normalized == null) {
            docs = repo.findAllByOrderByKindAscSortAsc();
            if (onlyEnabled) {
                docs = docs.stream().filter(doc -> doc.enabled).toList();
            }
        } else if (onlyEnabled) {
            docs = repo.findByKindAndEnabledTrueOrderBySortAsc(normalized);
        } else {
            docs = repo.findByKindOrderBySortAsc(normalized);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (KioskAssetDoc doc : docs) {
            rows.add(view(doc));
        }
        return rows;
    }

    public Map<String, Object> save(Map<String, Object> fields, MultipartFile file) {
        String id = text(fields.get("id"));
        KioskAssetDoc doc = id == null || id.isBlank()
                ? new KioskAssetDoc()
                : repo.findById(id).orElseThrow(() -> BizException.notFound("素材不存在"));

        if (fields.containsKey("kind")) {
            String kind = KioskAssetDoc.normalizeKind(text(fields.get("kind")));
            if (kind == null) {
                throw BizException.badRequest("请选择素材类型");
            }
            doc.kind = kind;
        }
        if (doc.kind == null) {
            throw BizException.badRequest("请选择素材类型");
        }
        if (fields.containsKey("name")) {
            String name = text(fields.get("name"));
            if (name == null || name.isBlank()) {
                throw BizException.badRequest("请填写素材名称");
            }
            doc.name = name.trim();
        }
        if (doc.name == null || doc.name.isBlank()) {
            throw BizException.badRequest("请填写素材名称");
        }
        if (fields.containsKey("prompt")) {
            doc.prompt = text(fields.get("prompt"));
        }
        if (fields.containsKey("enabled")) {
            doc.enabled = parseBool(fields.get("enabled"), true);
        }
        if (fields.containsKey("sort")) {
            doc.sort = parseInt(fields.get("sort"), doc.sort);
        }
        if (file != null && !file.isEmpty()) {
            String oldImage = doc.imagePath;
            String ext = FileStore.extensionOf(file.getOriginalFilename(), "jpg");
            try {
                doc.imagePath = fileStore.save("asset", file.getBytes(), ext);
            } catch (Exception ex) {
                throw BizException.badRequest("素材图片读取失败，请重新选择");
            }
            if (oldImage != null && !oldImage.isBlank() && !oldImage.equals(doc.imagePath)) {
                fileStore.delete(oldImage);
            }
        }
        if (doc.imagePath == null || doc.imagePath.isBlank()) {
            throw BizException.badRequest("请上传素材图片");
        }
        if (doc.createdAt == null) {
            doc.createdAt = clock.instant();
        }
        doc = repo.save(doc);
        return view(doc);
    }

    public void delete(String id) {
        KioskAssetDoc doc = repo.findById(id).orElseThrow(() -> BizException.notFound("素材不存在"));
        repo.delete(doc);
        fileStore.delete(doc.imagePath);
    }

    public KioskAssetDoc find(String id) {
        return id == null || id.isBlank() ? null : repo.findById(id).orElse(null);
    }

    public KioskAssetDoc require(String id, String kind, String label) {
        if (id == null || id.isBlank()) {
            throw BizException.badRequest("请选择" + label);
        }
        KioskAssetDoc doc = repo.findById(id).orElseThrow(() -> BizException.notFound(label + "不存在"));
        if (!kind.equals(doc.kind)) {
            throw BizException.badRequest("所选" + label + "不存在");
        }
        if (!doc.enabled) {
            throw BizException.badRequest("所选" + label + "已下架，请重新选择");
        }
        return doc;
    }

    public byte[] imageOf(KioskAssetDoc doc, String label) {
        try {
            return fileStore.load(doc.imagePath).bytes();
        } catch (RuntimeException ex) {
            throw BizException.badRequest(label + "图片缺失，请联系管理员重新上传");
        }
    }

    public Map<String, Object> view(KioskAssetDoc doc) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", doc.id);
        row.put("kind", doc.kind);
        row.put("name", doc.name);
        row.put("prompt", doc.prompt);
        row.put("imageUrl", doc.imagePath == null ? null : IMAGE_URL_PREFIX + doc.imagePath);
        row.put("enabled", doc.enabled);
        row.put("sort", doc.sort);
        row.put("createdAt", doc.createdAt == null ? null : doc.createdAt.toString());
        return row;
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static boolean parseBool(Object value, boolean fallback) {
        if (value instanceof Boolean b) {
            return b;
        }
        String text = text(value);
        return text == null || text.isBlank() ? fallback : Boolean.parseBoolean(text);
    }

    private static int parseInt(Object value, int fallback) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (RuntimeException ex) {
            return fallback;
        }
    }
}
