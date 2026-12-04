package com.zjgsu.scy.registration.messaging;

import org.springframework.amqp.core.DirectExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MessagingConfig {
    @Bean
    DirectExchange boardgameEventsExchange() {
        return new DirectExchange("boardgame.events", true, false);
    }
}
