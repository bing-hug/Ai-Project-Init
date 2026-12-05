package com.annualmeeting.service.signin;

import com.annualmeeting.service.booking.BookingDoc;
import com.annualmeeting.service.booking.BookingRepo;
import com.annualmeeting.service.event.EventDoc;
import com.annualmeeting.service.event.EventRepo;
import com.annualmeeting.service.event.EventService;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

/**
 * 核销状态机，顺序固定；判重靠 signed=false 的条件更新，两台机器同扫只成功一次。
 */
@Service
public class SigninService {

    public static final String SIGNED = "SIGNED";
    public static final String ALREADY_SIGNED = "ALREADY_SIGNED";
    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String NOT_STARTED = "NOT_STARTED";
    public static final String ENDED = "ENDED";
    public static final String WRONG_EVENT = "WRONG_EVENT";
    public static final String INVALID_CODE = "INVALID_CODE";
    public static final String LINK_INVALID = "LINK_INVALID";

    private final EventRepo eventRepo;
    private final BookingRepo bookingRepo;
    private final EventService eventService;
    private final SignCodes signCodes;
    private final MongoTemplate mongo;
    private final Clock clock;

    public SigninService(EventRepo eventRepo, BookingRepo bookingRepo, EventService eventService,
            SignCodes signCodes, MongoTemplate mongo, Clock clock) {
        this.eventRepo = eventRepo;
        this.bookingRepo = bookingRepo;
        this.eventService = eventService;
        this.signCodes = signCodes;
        this.mongo = mongo;
        this.clock = clock;
    }

    public Map<String, Object> scan(String code, String linkEventId) {
        Optional<EventDoc> linkEvent = linkEventId == null ? Optional.empty() : eventRepo.findById(linkEventId);
        if (linkEvent.isEmpty()) {
            return result(LINK_INVALID, "核销链接无效", null);
        }
        SignCodes.Parsed parsed = signCodes.parse(code);
        if (parsed == null) {
            return result(INVALID_CODE, "未知二维码", null);
        }
        Optional<EventDoc> codeEvent = eventRepo.findById(parsed.eventId());
        if (codeEvent.isEmpty()) {
            return result(INVALID_CODE, "未知二维码", null);
        }
        if (!parsed.eventId().equals(linkEventId)) {
            Map<String, Object> data = result(WRONG_EVENT, "非本场签到码", codeEvent.get().name);
            return data;
        }

        EventDoc event = linkEvent.get();
        Instant now = clock.instant();
        if (now.isBefore(event.startAt)) {
            Map<String, Object> data = result(NOT_STARTED, "活动未开始", event.name);
            data.put("startAt", event.startAt.toString());
            return data;
        }
        if (!now.isBefore(event.endAt)) {
            return result(ENDED, "活动已结束", event.name);
        }

        Optional<BookingDoc> existing = bookingRepo.findById(parsed.bookingId());
        if (existing.isEmpty()) {
            return result(NOT_FOUND, "查无预约记录", event.name);
        }

        Update update = new Update().set("signed", true).set("signedAt", now);
        var updateResult = mongo.updateFirst(
                Query.query(Criteria.where("_id").is(parsed.bookingId()).and("signed").is(false)),
                update, BookingDoc.class);

        BookingDoc booking = bookingRepo.findById(parsed.bookingId()).orElse(existing.get());
        if (updateResult.getModifiedCount() > 0) {
            Map<String, Object> data = result(SIGNED, "签到成功", event.name);
            data.put("school", booking.school);
            data.put("name", booking.name);
            data.put("phone", booking.phone);
            data.put("unit", booking.unit);
            data.put("signedAt", booking.signedAt == null ? now.toString() : booking.signedAt.toString());
            data.put("bookingId", booking.id);
            return data;
        }
        Map<String, Object> data = result(ALREADY_SIGNED, "该码已签到", event.name);
        data.put("school", booking.school);
        data.put("name", booking.name);
        data.put("phone", booking.phone);
        data.put("unit", booking.unit);
        data.put("signedAt", booking.signedAt == null ? null : booking.signedAt.toString());
        data.put("bookingId", booking.id);
        return data;
    }

    private Map<String, Object> result(String status, String message, String eventName) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", status);
        data.put("message", message);
        data.put("eventName", eventName);
        return data;
    }
}
