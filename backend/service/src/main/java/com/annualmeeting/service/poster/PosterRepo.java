package com.annualmeeting.service.poster;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

public interface PosterRepo extends MongoRepository<PosterDoc, String> {

    List<PosterDoc> findByEventIdAndKindOrderByCreatedAtDesc(String eventId, String kind);

    List<PosterDoc> findByEventIdOrderByCreatedAtDesc(String eventId);

    List<PosterDoc> findByEventIdOrderByCreatedAtAsc(String eventId);

    Page<PosterDoc> findByEventIdAndKind(String eventId, String kind, Pageable pageable);

    /** openids 是数组，这里显式写查询，避免派生关键字在不同版本下语义不一致。 */
    @Query("{'eventId': ?0, 'openids': ?1, 'kind': ?2}")
    Page<PosterDoc> findByEventIdAndOpenidsContainingAndKind(String eventId, String openid,
            String kind, Pageable pageable);
}
