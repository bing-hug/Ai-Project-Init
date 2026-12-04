package com.aiproject.init.service.poster;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PosterTemplateRepo extends MongoRepository<PosterTemplateDoc, String> {

    List<PosterTemplateDoc> findByEnabledTrueOrderBySortAsc();

    List<PosterTemplateDoc> findAllByOrderBySortAsc();
}
