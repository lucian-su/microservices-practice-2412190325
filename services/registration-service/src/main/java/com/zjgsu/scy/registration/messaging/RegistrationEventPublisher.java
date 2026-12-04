package com.zjgsu.scy.registration.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

@Component
public class RegistrationEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(RegistrationEventPublisher.class);
    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;

    public RegistrationEventPublisher(RabbitTemplate rabbitTemplate, JsonMapper jsonMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.jsonMapper = jsonMapper;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(RegistrationCreated event) {
        try {
            String payload = jsonMapper.writeValueAsString(event);
            rabbitTemplate.convertAndSend("boardgame.events", "registration.created", payload);
            log.info("Sent RegistrationCreated event eventId={}, registrationId={}",
                    event.eventId(), event.registrationId());
        } catch (RuntimeException failure) {
            log.error("Could not send RegistrationCreated event eventId={}, registrationId={}",
                    event.eventId(), event.registrationId(), failure);
        }
    }
}
