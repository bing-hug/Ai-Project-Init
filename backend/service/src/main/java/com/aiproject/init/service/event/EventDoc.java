package com.aiproject.init.service.event;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 场次。状态不落库，由当前时间与 startAt/endAt 现算。
 */
@Document("event")
public class EventDoc {

    @Id
    public String id;

    public String name;

    public Instant startAt;

    public Instant endAt;

    public String themeText;

    public String logoUrl;

    public boolean bookingEnabled = true;

    public Instant createdAt;
}
