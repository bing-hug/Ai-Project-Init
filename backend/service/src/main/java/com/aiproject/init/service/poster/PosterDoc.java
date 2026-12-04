package com.aiproject.init.service.poster;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 原图 / 个人成品 / 大合照都在这里。kind：PHOTO 原图，POSTER 个人，GROUP 大合照。
 */
@Document("poster")
@CompoundIndex(name = "event_kind_created", def = "{'eventId': 1, 'kind': 1, 'createdAt': -1}")
public class PosterDoc {

    public static final String KIND_PHOTO = "PHOTO";
    public static final String KIND_POSTER = "POSTER";
    public static final String KIND_GROUP = "GROUP";

    @Id
    public String id;

    public String eventId;

    public String kind;

    public String publicId;

    public String photoPath;

    public String resultPath;

    public String templateId;

    /** true=新海报只保留 AI 画面（无模板框/底部文案）；旧数据为 null，大合照按旧版裁切 */
    public Boolean fullBleed;

    /** 生成时实际使用的提示词与风格快照，模板后续被改也能追溯 */
    public String aiPrompt;

    public String aiStyleKey;

    public String aiTemplateName;

    public Instant createdAt;
}
