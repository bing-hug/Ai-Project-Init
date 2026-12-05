package com.annualmeeting.service.booking;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 一条预约 = 一个微信在某场。来访资料签到前可改，签到后锁定。
 */
@Document("booking")
@CompoundIndex(name = "event_created", def = "{'eventId': 1, 'createdAt': -1}")
@CompoundIndex(name = "event_signed", def = "{'eventId': 1, 'signed': 1}")
@CompoundIndex(name = "event_openid_unique", def = "{'eventId': 1, 'openid': 1}", unique = true)
public class BookingDoc {

    @Id
    public String id;

    public String eventId;

    public String openid;

    public String school;

    public String name;

    public String phone;

    public String unit;

    public boolean signed;

    public Instant signedAt;

    public Instant createdAt;
}
