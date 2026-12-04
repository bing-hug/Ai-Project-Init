package com.aiproject.init.service.event;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface EventRepo extends MongoRepository<EventDoc, String> {

    List<EventDoc> findAllByOrderByStartAtDesc();
}
