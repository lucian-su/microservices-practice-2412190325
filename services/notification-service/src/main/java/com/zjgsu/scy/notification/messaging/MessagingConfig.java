package com.zjgsu.scy.notification.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MessagingConfig {
    @Bean
    DirectExchange boardgameEventsExchange() {
        return new DirectExchange("boardgame.events", true, false);
    }

    @Bean
    DirectExchange boardgameDeadLetterExchange() {
        return new DirectExchange("boardgame.events.dlx", true, false);
    }

    @Bean
    Queue registrationNotificationQueue() {
        return QueueBuilder.durable("boardgame.registration.notification")
                .deadLetterExchange("boardgame.events.dlx")
                .deadLetterRoutingKey("registration.failed")
                .build();
    }

    @Bean
    Queue registrationDeadLetterQueue() {
        return QueueBuilder.durable("boardgame.registration.dead").build();
    }

    @Bean
    Binding registrationNotificationBinding() {
        return BindingBuilder.bind(registrationNotificationQueue())
                .to(boardgameEventsExchange()).with("registration.created");
    }

    @Bean
    Binding registrationDeadLetterBinding() {
        return BindingBuilder.bind(registrationDeadLetterQueue())
                .to(boardgameDeadLetterExchange()).with("registration.failed");
    }
}
