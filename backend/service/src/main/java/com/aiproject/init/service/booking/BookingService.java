package com.aiproject.init.service.booking;

import com.aiproject.init.service.common.BizException;
import com.aiproject.init.service.event.EventDoc;
import com.aiproject.init.service.event.EventService;
import com.aiproject.init.service.signin.SignCodes;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/**
 * 预约：只有姓名 + 届别，不做查重；提交 10 秒内同人同场视为重复点击，直接返回已建记录。
 */
@Service
public class BookingService {

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final BookingRepo repo;
    private final EventService eventService;
    private final SignCodes signCodes;
    private final Clock clock;

    public BookingService(BookingRepo repo, EventService eventService, SignCodes signCodes, Clock clock) {
        this.repo = repo;
        this.eventService = eventService;
        this.signCodes = signCodes;
        this.clock = clock;
    }

    public Map<String, Object> create(Map<String, Object> body) {
        String eventId = str(body.get("eventId"));
        EventDoc event = eventService.mustFind(eventId);
        String name = str(body.get("name"));
        String gradYear = str(body.get("gradYear"));
        if (name == null || name.isBlank()) {
            throw BizException.badRequest("请填写姓名");
        }
        if (gradYear == null || gradYear.isBlank()) {
            throw BizException.badRequest("请填写届别");
        }
        final String finalName = name.trim();
        final String finalGradYear = gradYear.trim();

        if (!event.bookingEnabled) {
            throw BizException.badRequest("本场预约已关闭");
        }
        if (EventService.STATUS_ENDED.equals(eventService.statusOf(event))) {
            throw BizException.badRequest("活动已结束，预约已停止");
        }

        Instant now = clock.instant();
        BookingDoc doc = repo
                .findFirstByEventIdAndNameAndGradYearAndCreatedAtAfterOrderByCreatedAtDesc(
                        eventId, finalName, finalGradYear, now.minusSeconds(10))
                .orElseGet(() -> {
                    BookingDoc fresh = new BookingDoc();
                    fresh.eventId = eventId;
                    fresh.name = finalName;
                    fresh.gradYear = finalGradYear;
                    fresh.signed = false;
                    fresh.createdAt = now;
                    return repo.save(fresh);
                });

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("bookingId", doc.id);
        data.put("code", signCodes.code(doc.id, eventId));
        data.put("eventId", eventId);
        data.put("eventName", event.name);
        data.put("name", doc.name);
        data.put("gradYear", doc.gradYear);
        data.put("startAt", event.startAt.toString());
        data.put("createdAt", doc.createdAt.toString());
        return data;
    }

    public Map<String, Object> list(String eventId, String keyword, String signedFilter,
            int page, int size) {
        EventDoc event = eventService.mustFind(eventId);
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 200);
        PageRequest pageable = PageRequest.of(safePage - 1, safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt"));

        String kw = keyword == null ? "" : keyword.trim();
        Boolean signed = null;
        if ("SIGNED".equalsIgnoreCase(signedFilter)) {
            signed = true;
        } else if ("UNSIGNED".equalsIgnoreCase(signedFilter)) {
            signed = false;
        }

        Page<BookingDoc> result;
        if (!kw.isEmpty() && signed != null) {
            result = repo.findByEventIdAndNameContainingAndSigned(eventId, kw, signed, pageable);
        } else if (!kw.isEmpty()) {
            result = repo.findByEventIdAndNameContaining(eventId, kw, pageable);
        } else if (signed != null) {
            result = repo.findByEventIdAndSigned(eventId, signed, pageable);
        } else {
            result = repo.findByEventId(eventId, pageable);
        }

        long total = repo.countByEventId(eventId);
        long signedCount = repo.countByEventIdAndSigned(eventId, true);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (BookingDoc doc : result.getContent()) {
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
        data.put("count", result.getTotalElements());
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

            String[] heads = {"姓名", "届别", "是否已签到", "签到时间", "预约时间"};
            Row head = sheet.createRow(0);
            for (int i = 0; i < heads.length; i++) {
                head.createCell(i).setCellValue(heads[i]);
                head.getCell(i).setCellStyle(headStyle);
                sheet.setColumnWidth(i, 18 * 256);
            }
            int index = 1;
            for (BookingDoc doc : rows) {
                Row row = sheet.createRow(index++);
                row.createCell(0).setCellValue(doc.name == null ? "" : doc.name);
                row.createCell(1).setCellValue(doc.gradYear == null ? "" : doc.gradYear);
                row.createCell(2).setCellValue(doc.signed ? "已签到" : "未签到");
                row.createCell(3).setCellValue(doc.signedAt == null ? "" : TIME_FMT.format(doc.signedAt));
                row.createCell(4).setCellValue(doc.createdAt == null ? "" : TIME_FMT.format(doc.createdAt));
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
        row.put("name", doc.name);
        row.put("gradYear", doc.gradYear);
        row.put("signed", doc.signed);
        row.put("signedAt", doc.signedAt == null ? null : doc.signedAt.toString());
        row.put("createdAt", doc.createdAt == null ? null : doc.createdAt.toString());
        return row;
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}

