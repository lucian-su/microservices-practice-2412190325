package com.zjgsu.scy.registration.config;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RefreshScope
@RestController
public class Week10ConfigController {
    @Value("${boardgame.registration.warning-threshold:-1}")
    private double warningThreshold;

    @Value("${boardgame.registration.environment:unconfigured}")
    private String environment;

    @GetMapping("/api/config/info")
    public Map<String, Object> info() {
        return Map.of(
            "service", "registration-service",
            "environment", environment,
            "warningThreshold", warningThreshold
        );
    }
}
