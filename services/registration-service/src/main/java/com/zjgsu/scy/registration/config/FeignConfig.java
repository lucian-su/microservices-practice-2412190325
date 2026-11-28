package com.zjgsu.scy.registration.config;
import feign.RequestInterceptor;
import feign.Retryer;
import java.util.UUID;
import org.springframework.context.annotation.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
@Configuration
public class FeignConfig {
    @Bean Retryer neverRetry() { return Retryer.NEVER_RETRY; }
    @Bean RequestInterceptor requestId() {
        return template -> {
            var attrs = RequestContextHolder.getRequestAttributes();
            String id = attrs instanceof ServletRequestAttributes s
                ? (String) s.getRequest().getAttribute("requestId") : null;
            template.header("X-Request-Id", id == null ? UUID.randomUUID().toString() : id);
        };
    }
}
