package com.annualmeeting.service.kiosk;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface KioskAssetRepo extends MongoRepository<KioskAssetDoc, String> {

    List<KioskAssetDoc> findByKindAndEnabledTrueOrderBySortAsc(String kind);

    List<KioskAssetDoc> findByKindOrderBySortAsc(String kind);

    List<KioskAssetDoc> findAllByOrderByKindAscSortAsc();

    long countByKind(String kind);
}
