package com.aiproject.init.service.poster;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PosterRepo extends MongoRepository<PosterDoc, String> {

    List<PosterDoc> findByEventIdAndKindOrderByCreatedAtDesc(String eventId, String kind);

    List<PosterDoc> findByEventIdOrderByCreatedAtDesc(String eventId);

    List<PosterDoc> findByEventIdOrderByCreatedAtAsc(String eventId);

    long countByEventIdAndKind(String eventId, String kind);
}
