package com.aiproject.init.service.booking;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BookingRepo extends MongoRepository<BookingDoc, String> {

    Optional<BookingDoc> findFirstByEventIdAndNameAndGradYearAndCreatedAtAfterOrderByCreatedAtDesc(
            String eventId, String name, String gradYear, Instant after);

    List<BookingDoc> findByEventIdOrderByCreatedAtAsc(String eventId);

    Page<BookingDoc> findByEventId(String eventId, Pageable pageable);

    Page<BookingDoc> findByEventIdAndNameContaining(String eventId, String name, Pageable pageable);

    Page<BookingDoc> findByEventIdAndSigned(String eventId, boolean signed, Pageable pageable);

    Page<BookingDoc> findByEventIdAndNameContainingAndSigned(
            String eventId, String name, boolean signed, Pageable pageable);

    long countByEventId(String eventId);

    long countByEventIdAndSigned(String eventId, boolean signed);

    void deleteByEventId(String eventId);
}
