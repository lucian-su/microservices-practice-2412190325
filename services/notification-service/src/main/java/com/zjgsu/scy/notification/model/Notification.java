package com.zjgsu.scy.notification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "notifications")
public class Notification {
    @Id
    @Column(length = 36)
    private String eventId;
    @Column(nullable = false)
    private Long registrationId;
    @Column(nullable = false)
    private Long memberId;
    @Column(nullable = false)
    private Long activityId;
    @Column(nullable = false, length = 512)
    private String message;
    @Column(nullable = false, length = 40)
    private String occurredAt;

    protected Notification() {}

    public Notification(String eventId, Long registrationId, Long memberId,
                        Long activityId, String message, String occurredAt) {
        this.eventId = eventId;
        this.registrationId = registrationId;
        this.memberId = memberId;
        this.activityId = activityId;
        this.message = message;
        this.occurredAt = occurredAt;
    }

    public String getEventId() { return eventId; }
    public Long getRegistrationId() { return registrationId; }
    public Long getMemberId() { return memberId; }
    public Long getActivityId() { return activityId; }
    public String getMessage() { return message; }
    public String getOccurredAt() { return occurredAt; }
}
