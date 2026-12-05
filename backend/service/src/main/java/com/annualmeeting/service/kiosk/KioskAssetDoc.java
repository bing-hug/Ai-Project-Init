package com.annualmeeting.service.kiosk;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 打卡素材：服装与背景同构，靠 kind 区分。素材全场次共用，场次只控制打卡开放时间。
 */
@Document("kiosk_asset")
@CompoundIndex(name = "kind_enabled_sort", def = "{'kind': 1, 'enabled': 1, 'sort': 1}")
public class KioskAssetDoc {

    public static final String KIND_OUTFIT = "OUTFIT";
    public static final String KIND_BACKGROUND = "BACKGROUND";

    @Id
    public String id;

    public String kind;

    public String name;

    /** FileStore publicId，存的是素材原图，也是 AI 的参考图。 */
    public String imagePath;

    /** 生成海报时追加给模型的服装/场景描述。 */
    public String prompt;

    public boolean enabled = true;

    public int sort;

    public Instant createdAt;

    public static String normalizeKind(String kind) {
        if (kind == null) {
            return null;
        }
        String value = kind.trim().toUpperCase();
        return KIND_OUTFIT.equals(value) || KIND_BACKGROUND.equals(value) ? value : null;
    }
}
