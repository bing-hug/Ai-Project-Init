package com.annualmeeting.service.poster;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 原图 / 个人成品 / 大合照都在这里。kind：PHOTO 原图，POSTER 个人，GROUP 大合照。
 * 个人成品记录下单时选的服装与背景，并保留提示词与名称快照；素材后续被改也能追溯。
 * openids 记录认领/创建这张海报的微信；一体机海报可以被多人同时认领。
 */
@Document("poster")
@CompoundIndex(name = "event_kind_created", def = "{'eventId': 1, 'kind': 1, 'createdAt': -1}")
@CompoundIndex(name = "event_openids_kind_created", def = "{'eventId': 1, 'openids': 1, 'kind': 1, 'createdAt': -1}")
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

    /** 拥有这张海报的微信；手机创建时写入一个，一体机海报可被多人扫码认领。 */
    public List<String> openids = new ArrayList<>();

    /** 一体机海报的认领凭证哈希；凭证在有效期内可被多人使用。 */
    public String claimTokenHash;

    /** 认领凭证有效期，过期后不能再认领，但已在个人列表里的不受影响。 */
    public Instant claimExpiresAt;

    public String outfitId;

    public String backgroundId;

    public String outfitName;

    public String backgroundName;

    /** true=新海报只保留 AI 画面（无模板框/底部文案）；旧数据为 null，大合照按旧版裁切 */
    public Boolean fullBleed;

    /** 生成时实际使用的完整提示词快照 */
    public String aiPrompt;

    public Instant createdAt;
}
