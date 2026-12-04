package com.aiproject.init.service.booking;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 一条预约 = 一个校友在某场。只有姓名与届别，没有手机号，也不做查重。
 */
@Document("booking")
@CompoundIndex(name = "event_created", def = "{'eventId': 1, 'createdAt': -1}")
@CompoundIndex(name = "event_signed", def = "{'eventId': 1, 'signed': 1}")
public class BookingDoc {

    @Id
    public String id;

    public String eventId;

    public String name;

    public String gradYear;

    public boolean signed;

    public Instant signedAt;

    public Instant createdAt;
}
