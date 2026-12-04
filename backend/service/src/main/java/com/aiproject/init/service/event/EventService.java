package com.aiproject.init.service.event;

import com.aiproject.init.service.booking.BookingRepo;
import com.aiproject.init.service.common.BizException;
import com.aiproject.init.service.common.PublicAddress;
import com.aiproject.init.service.common.TimeParser;
import com.aiproject.init.service.config.AppProps;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 场次：建、改、查。状态由时间现算；已结束的场次锁定起止时间；不提供删除。
 */
@Service
public class EventService {

    public static final String STATUS_NOT_STARTED = "NOT_STARTED";
    public static final String STATUS_RUNNING = "RUNNING";
    public static final String STATUS_ENDED = "ENDED";

    private final EventRepo repo;
    private final BookingRepo bookingRepo;
    private final AppProps props;
    private final Clock clock;

    public EventService(EventRepo repo, BookingRepo bookingRepo, AppProps props, Clock clock) {
        this.repo = repo;
        this.bookingRepo = bookingRepo;
        this.props = props;
        this.clock = clock;
    }

    public List<Map<String, Object>> list() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (EventDoc doc : repo.findAllByOrderByStartAtDesc()) {
            rows.add(view(doc, true));
        }
        return rows;
    }

    public Map<String, Object> detail(String eventId) {
        return view(mustFind(eventId), false);
    }

    public EventDoc mustFind(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            throw BizException.notFound("场次不存在");
        }
        return repo.findById(eventId).orElseThrow(() -> BizException.notFound("场次不存在"));
    }

    public Map<String, Object> create(Map<String, Object> body) {
        EventDoc doc = new EventDoc();
        doc.name = requireName(body.get("name"));
        doc.startAt = TimeParser.parse(str(body.get("startAt")), "开始时间");
        doc.endAt = TimeParser.parse(str(body.get("endAt")), "结束时间");
        if (!doc.endAt.isAfter(doc.startAt)) {
            throw BizException.badRequest("结束时间必须晚于开始时间");
        }
        doc.themeText = str(body.get("themeText"));
        doc.logoUrl = str(body.get("logoUrl"));
        doc.bookingEnabled = bool(body.get("bookingEnabled"), true);
        doc.createdAt = clock.instant();
        repo.save(doc);
        return view(doc, true);
    }

    public Map<String, Object> update(Map<String, Object> body) {
        EventDoc doc = mustFind(str(body.get("id")));
        String name = requireName(body.get("name"));
        Instant startAt = TimeParser.parse(str(body.get("startAt")), "开始时间");
        Instant endAt = TimeParser.parse(str(body.get("endAt")), "结束时间");
        if (!endAt.isAfter(startAt)) {
            throw BizException.badRequest("结束时间必须晚于开始时间");
        }
        boolean timeChanged = !startAt.equals(doc.startAt) || !endAt.equals(doc.endAt);
        if (timeChanged && statusOf(doc).equals(STATUS_ENDED)) {
            throw BizException.badRequest("活动已结束，起止时间已锁定");
        }
        doc.name = name;
        doc.startAt = startAt;
        doc.endAt = endAt;
        doc.themeText = str(body.get("themeText"));
        doc.logoUrl = str(body.get("logoUrl"));
        doc.bookingEnabled = bool(body.get("bookingEnabled"), doc.bookingEnabled);
        repo.save(doc);
        return view(doc, true);
    }

    public String statusOf(EventDoc doc) {
        Instant now = clock.instant();
        if (now.isBefore(doc.startAt)) {
            return STATUS_NOT_STARTED;
        }
        if (!now.isBefore(doc.endAt)) {
            return STATUS_ENDED;
        }
        return STATUS_RUNNING;
    }

    public String publicUrl(String path) {
        String base = PublicAddress.resolve(props.publicBaseUrl());
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    private Map<String, Object> view(EventDoc doc, boolean withCounts) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", doc.id);
        row.put("name", doc.name);
        row.put("startAt", doc.startAt == null ? null : doc.startAt.toString());
        row.put("endAt", doc.endAt == null ? null : doc.endAt.toString());
        row.put("themeText", doc.themeText);
        row.put("logoUrl", doc.logoUrl);
        row.put("bookingEnabled", doc.bookingEnabled);
        row.put("status", statusOf(doc));
        row.put("bookingUrl", publicUrl("/#/booking?eventId=" + doc.id));
        row.put("checkinUrl", publicUrl("/#/checkin?eventId=" + doc.id));
        row.put("kioskUrl", publicUrl("/#/kiosk/photo?eventId=" + doc.id));
        if (withCounts) {
            long total = bookingRepo.countByEventId(doc.id);
            long signed = bookingRepo.countByEventIdAndSigned(doc.id, true);
            row.put("total", total);
            row.put("signed", signed);
            row.put("unsigned", total - signed);
        }
        return row;
    }

    private String requireName(Object value) {
        String name = str(value);
        if (name == null || name.isBlank()) {
            throw BizException.badRequest("请填写场次名称");
        }
        return name.trim();
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static boolean bool(Object value, boolean fallback) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof String s) {
            return Boolean.parseBoolean(s);
        }
        return fallback;
    }
}
