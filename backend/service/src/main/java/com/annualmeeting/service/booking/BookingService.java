package com.annualmeeting.service.booking;

import com.annualmeeting.service.common.BizException;
import com.annualmeeting.service.event.EventDoc;
import com.annualmeeting.service.event.EventService;
import com.annualmeeting.service.signin.SignCodes;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

/**
 * 预约：微信 openid 是同一场次内的唯一身份，学校/姓名/手机号/单位是参会资料。
 * 同一个人在同一场次重复进入只会更新资料并复用同一条预约与签到码；签到后资料锁定。
 */
@Service
public class BookingService {

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private static final Pattern PHONE = Pattern.compile("^1[3-9]\\d{9}$");

    private final BookingRepo repo;
    private final EventService eventService;
    private final SignCodes signCodes;
    private final MongoTemplate mongo;
    private final Clock clock;

    public BookingService(BookingRepo repo, EventService eventService, SignCodes signCodes,
            MongoTemplate mongo, Clock clock) {
        this.repo = repo;
        this.eventService = eventService;
        this.signCodes = signCodes;
        this.mongo = mongo;
        this.clock = clock;
    }

    public Map<String, Object> create(Map<String, Object> body, String openid) {
        if (openid == null || openid.isBlank()) {
            throw BizException.unauthorized("微信授权已失效，请重新进入");
        }
        String eventId = str(body.get("eventId"));
        EventDoc event = eventService.mustFind(eventId);
        String school = requireText(body, "school", "学校", 2, 30);
        String name = requireText(body, "name", "姓名", 2, 30);
        String phone = requireText(body, "phone", "手机号", 1, 30);
        String unit = requireText(body, "unit", "单位", 2, 30);
        if (!PHONE.matcher(phone).matches()) {
            throw BizException.badRequest("请填写正确的 11 位手机号");
        }

        if (!event.bookingEnabled) {
            throw BizException.badRequest("本场预约已关闭");
        }
        if (EventService.STATUS_ENDED.equals(eventService.statusOf(event))) {
            throw BizException.badRequest("活动已结束，预约已停止");
        }

        Instant now = clock.instant();
        BookingDoc doc = repo.findByEventIdAndOpenid(eventId, openid).orElse(null);
        if (doc == null) {
            BookingDoc fresh = new BookingDoc();
            fresh.eventId = eventId;
            fresh.openid = openid;
            fresh.school = school;
            fresh.name = name;
            fresh.phone = phone;
            fresh.unit = unit;
            fresh.signed = false;
            fresh.createdAt = now;
            try {
                doc = repo.save(fresh);
            } catch (DuplicateKeyException ex) {
                // 同一微信并发提交：唯一索引兜底，回到“更新已有预约”的分支。
                doc = repo.findByEventIdAndOpenid(eventId, openid)
                        .orElseThrow(() -> BizException.badRequest("预约提交冲突，请重试"));
            }
        }
        if (doc.signed) {
            return result(doc, event);
        }
        doc.school = school;
        doc.name = name;
        doc.phone = phone;
        doc.unit = unit;
        doc = repo.save(doc);
        return result(doc, event);
    }

    private Map<String, Object> result(BookingDoc doc, EventDoc event) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("bookingId", doc.id);
        data.put("code", signCodes.code(doc.id, event.id));
        data.put("eventId", event.id);
        data.put("eventName", event.name);
        data.put("school", doc.school);
        data.put("name", doc.name);
        data.put("phone", doc.phone);
        data.put("unit", doc.unit);
        data.put("signed", doc.signed);
        data.put("startAt", event.startAt.toString());
        data.put("createdAt", doc.createdAt == null ? null : doc.createdAt.toString());
        return data;
    }

    /**
     * 微信回跳后先查当前微信在本场是否已有预约，用于回填资料与直接展示签到码。
     */
    public Map<String, Object> current(String eventId, String openid) {
        EventDoc event = eventService.mustFind(eventId);
        if (openid == null || openid.isBlank()) {
            return null;
        }
        BookingDoc doc = repo.findByEventIdAndOpenid(eventId, openid).orElse(null);
        return doc == null ? null : result(doc, event);
    }

    public Map<String, Object> list(String eventId, String keyword, String signedFilter,
            int page, int size) {
        EventDoc event = eventService.mustFind(eventId);
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 200);

        String kw = keyword == null ? "" : keyword.trim();
        Boolean signed = null;
        if ("SIGNED".equalsIgnoreCase(signedFilter)) {
            signed = true;
        } else if ("UNSIGNED".equalsIgnoreCase(signedFilter)) {
            signed = false;
        }

        List<Criteria> ands = new ArrayList<>();
        ands.add(Criteria.where("eventId").is(eventId));
        if (signed != null) {
            ands.add(Criteria.where("signed").is(signed));
        }
        if (!kw.isEmpty()) {
            Pattern pattern = Pattern.compile(Pattern.quote(kw), Pattern.CASE_INSENSITIVE);
            ands.add(new Criteria().orOperator(
                    Criteria.where("school").regex(pattern),
                    Criteria.where("name").regex(pattern),
                    Criteria.where("phone").regex(pattern),
                    Criteria.where("unit").regex(pattern)));
        }
        Criteria criteria = new Criteria().andOperator(ands.toArray(Criteria[]::new));

        Query query = Query.query(criteria)
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .skip((long) (safePage - 1) * safeSize)
                .limit(safeSize);
        List<BookingDoc> docs = mongo.find(query, BookingDoc.class);
        long count = mongo.count(Query.query(criteria), BookingDoc.class);
        long total = repo.countByEventId(eventId);
        long signedCount = repo.countByEventIdAndSigned(eventId, true);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (BookingDoc doc : docs) {
            rows.add(view(doc));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("eventId", eventId);
        data.put("eventName", event.name);
        data.put("total", total);
        data.put("signed", signedCount);
        data.put("unsigned", total - signedCount);
        data.put("page", safePage);
        data.put("size", safeSize);
        data.put("count", count);
        data.put("list", rows);
        return data;
    }

    public Map<String, Object> detail(String bookingId) {
        BookingDoc doc = mustFind(bookingId);
        return view(doc);
    }

    public void remove(String bookingId) {
        BookingDoc doc = mustFind(bookingId);
        repo.delete(doc);
    }

    public byte[] export(String eventId) {
        EventDoc event = eventService.mustFind(eventId);
        List<BookingDoc> rows = repo.findByEventIdOrderByCreatedAtAsc(eventId);
        try (XSSFWorkbook workbook = new XSSFWorkbook();
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("预约名单");
            CellStyle headStyle = workbook.createCellStyle();
            Font bold = workbook.createFont();
            bold.setBold(true);
            headStyle.setFont(bold);

            String[] heads = {"学校", "姓名", "手机号", "单位", "是否已签到", "签到时间", "预约时间"};
            Row head = sheet.createRow(0);
            for (int i = 0; i < heads.length; i++) {
                head.createCell(i).setCellValue(heads[i]);
                head.getCell(i).setCellStyle(headStyle);
                sheet.setColumnWidth(i, 18 * 256);
            }
            int index = 1;
            for (BookingDoc doc : rows) {
                Row row = sheet.createRow(index++);
                row.createCell(0).setCellValue(doc.school == null ? "" : doc.school);
                row.createCell(1).setCellValue(doc.name == null ? "" : doc.name);
                row.createCell(2).setCellValue(doc.phone == null ? "" : doc.phone);
                row.createCell(3).setCellValue(doc.unit == null ? "" : doc.unit);
                row.createCell(4).setCellValue(doc.signed ? "已签到" : "未签到");
                row.createCell(5).setCellValue(doc.signedAt == null ? "" : TIME_FMT.format(doc.signedAt));
                row.createCell(6).setCellValue(doc.createdAt == null ? "" : TIME_FMT.format(doc.createdAt));
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("导出失败：" + event.name, ex);
        }
    }

    private BookingDoc mustFind(String bookingId) {
        if (bookingId == null || bookingId.isBlank()) {
            throw BizException.notFound("预约记录不存在");
        }
        return repo.findById(bookingId).orElseThrow(() -> BizException.notFound("预约记录不存在"));
    }

    private Map<String, Object> view(BookingDoc doc) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", doc.id);
        row.put("eventId", doc.eventId);
        row.put("school", doc.school);
        row.put("name", doc.name);
        row.put("phone", doc.phone);
        row.put("unit", doc.unit);
        row.put("signed", doc.signed);
        row.put("signedAt", doc.signedAt == null ? null : doc.signedAt.toString());
        row.put("createdAt", doc.createdAt == null ? null : doc.createdAt.toString());
        return row;
    }

    private static String requireText(Map<String, Object> body, String key, String label,
            int min, int max) {
        String value = str(body.get(key));
        if (value == null || value.isBlank()) {
            throw BizException.badRequest("请填写" + label);
        }
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw BizException.badRequest(label + "长度需为 " + min + "-" + max + " 个字符");
        }
        return trimmed;
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
