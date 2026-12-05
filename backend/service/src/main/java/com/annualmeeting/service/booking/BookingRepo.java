package com.annualmeeting.service.booking;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BookingRepo extends MongoRepository<BookingDoc, String> {

    Optional<BookingDoc> findByEventIdAndOpenid(String eventId, String openid);

    List<BookingDoc> findByEventIdOrderByCreatedAtAsc(String eventId);

    long countByEventId(String eventId);

    long countByEventIdAndSigned(String eventId, boolean signed);

    void deleteByEventId(String eventId);
}
