package com.zjgsu.scy.notification.messaging;

import com.zjgsu.scy.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class RegistrationCreatedListener {
    private static final Logger log = LoggerFactory.getLogger(RegistrationCreatedListener.class);
    private final NotificationService notifications;
    private final JsonMapper jsonMapper;

    public RegistrationCreatedListener(NotificationService notifications, JsonMapper jsonMapper) {
        this.notifications = notifications;
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = "boardgame.registration.notification")
    public void receive(String payload) {
        RegistrationCreated event = jsonMapper.readValue(payload, RegistrationCreated.class);
        if (event.eventId() == null || event.eventId().isBlank()
                || event.registrationId() == null || event.memberId() == null
                || event.activityId() == null || event.occurredAt() == null) {
            throw new IllegalArgumentException("RegistrationCreated event contains missing fields");
        }

        boolean stored = notifications.store(event.eventId(), event.registrationId(),
                event.memberId(), event.activityId(),
                "报名成功，活动编号：" + event.activityId(), event.occurredAt());
        if (stored) {
            log.info("Consumed RegistrationCreated event eventId={}, registrationId={}, memberId={}",
                    event.eventId(), event.registrationId(), event.memberId());
        } else {
            log.info("Ignored duplicate RegistrationCreated event eventId={}", event.eventId());
        }
    }

    public record RegistrationCreated(String eventId, Long registrationId,
                                      Long memberId, Long activityId, String occurredAt) {}
}
