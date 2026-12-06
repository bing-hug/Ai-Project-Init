package com.annualmeeting.service.poster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.annualmeeting.service.common.BizException;
import com.annualmeeting.service.event.EventDoc;
import com.annualmeeting.service.event.EventService;
import com.annualmeeting.service.file.FileStore;
import com.annualmeeting.service.kiosk.KioskAssetService;
import com.annualmeeting.service.settings.SettingsService;
import com.mongodb.client.result.UpdateResult;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;

class PosterGalleryTests {

    private static final String EVENT_ID = "event-1";
    private static final Instant NOW = Instant.parse("2026-12-06T08:00:00Z");

    private PosterRepo repo;
    private MongoTemplate mongo;
    private EventService eventService;
    private PosterService service;

    @BeforeEach
    void setUp() {
        repo = mock(PosterRepo.class);
        mongo = mock(MongoTemplate.class);
        eventService = mock(EventService.class);
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new PosterService(repo, mongo, eventService, mock(FileStore.class),
                mock(ImageComposer.class), mock(MockAiImageClient.class),
                mock(HttpAiImageClient.class), mock(KioskAssetService.class),
                mock(SettingsService.class), clock);

        EventDoc event = new EventDoc();
        event.id = EVENT_ID;
        event.name = "2026 校友年会";
        when(eventService.mustFind(EVENT_ID)).thenReturn(event);
    }

    @Test
    void galleryAllReturnsFinishedPostersAndPageInfo() {
        PosterDoc doc = poster("poster-1", null);
        when(repo.findByEventIdAndKind(eq(EVENT_ID), eq(PosterDoc.KIND_POSTER),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(doc),
                        PageRequest.of(0, 20), 21));

        Map<String, Object> data = service.gallery(EVENT_ID, "all", 1, 20, null);

        assertEquals("2026 校友年会", data.get("eventName"));
        assertEquals(21L, data.get("total"));
        assertEquals(true, data.get("hasMore"));
        assertEquals(1, ((List<?>) data.get("list")).size());
    }

    @Test
    void galleryMineWithoutOpenidIsUnauthorized() {
        BizException error = assertThrows(BizException.class,
                () -> service.gallery(EVENT_ID, "mine", 1, 20, null));
        assertEquals(401, error.status());
    }

    @Test
    void claimBindsAnonymousPosterToOpenid() {
        PosterDoc doc = poster("poster-1", null);
        doc.claimTokenHash = sha256("claim-token");
        doc.claimExpiresAt = NOW.plusSeconds(3600);
        when(repo.findById("poster-1")).thenReturn(Optional.of(doc));
        when(mongo.updateFirst(any(), any(), eq(PosterDoc.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        Map<String, Object> result = service.claim("poster-1", "claim-token", "openid-1");

        assertEquals(true, result.get("claimed"));
        verify(mongo).updateFirst(any(), any(), eq(PosterDoc.class));
    }

    @Test
    void claimIsIdempotentForSameOpenid() {
        PosterDoc doc = poster("poster-1", "openid-1");
        when(repo.findById("poster-1")).thenReturn(Optional.of(doc));

        Map<String, Object> result = service.claim("poster-1", "claim-token", "openid-1");

        assertEquals(true, result.get("claimed"));
    }

    @Test
    void claimAllowsMultipleOpenidsForSamePoster() {
        PosterDoc doc = poster("poster-1", "openid-2");
        doc.claimTokenHash = sha256("claim-token");
        doc.claimExpiresAt = NOW.plusSeconds(3600);
        when(repo.findById("poster-1")).thenReturn(Optional.of(doc));
        when(mongo.updateFirst(any(), any(), eq(PosterDoc.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        Map<String, Object> result = service.claim("poster-1", "claim-token", "openid-1");

        assertEquals(true, result.get("claimed"));
        verify(mongo).updateFirst(any(), any(), eq(PosterDoc.class));
    }

    @Test
    void claimRejectsExpiredToken() {
        PosterDoc doc = poster("poster-1", null);
        doc.claimTokenHash = sha256("claim-token");
        doc.claimExpiresAt = NOW.minusSeconds(1);
        when(repo.findById("poster-1")).thenReturn(Optional.of(doc));

        assertThrows(BizException.class,
                () -> service.claim("poster-1", "claim-token", "openid-1"));
    }

    @Test
    void claimFailsWhenConditionalUpdateLosesRace() {
        PosterDoc doc = poster("poster-1", null);
        doc.claimTokenHash = sha256("claim-token");
        doc.claimExpiresAt = NOW.plusSeconds(3600);
        PosterDoc latest = poster("poster-1", "openid-2");
        when(repo.findById("poster-1")).thenReturn(Optional.of(doc), Optional.of(latest));
        when(mongo.updateFirst(any(), any(), eq(PosterDoc.class)))
                .thenReturn(UpdateResult.acknowledged(0, 0L, null));

        assertThrows(BizException.class,
                () -> service.claim("poster-1", "claim-token", "openid-1"));
    }

    private PosterDoc poster(String id, String openid) {
        PosterDoc doc = new PosterDoc();
        doc.id = id;
        doc.eventId = EVENT_ID;
        doc.kind = PosterDoc.KIND_POSTER;
        doc.publicId = "public-1";
        doc.openids = openid == null ? new ArrayList<>() : new ArrayList<>(List.of(openid));
        doc.createdAt = NOW;
        return doc;
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
