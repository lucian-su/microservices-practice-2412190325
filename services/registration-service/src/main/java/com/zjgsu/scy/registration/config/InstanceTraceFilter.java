package com.zjgsu.scy.registration.config;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
@Component
public class InstanceTraceFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(InstanceTraceFilter.class);
    @Value("${INSTANCE_ID:registration-local}") private String instance;
    @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res,
            FilterChain chain) throws ServletException, IOException {
        String trace = req.getHeader("X-Request-Id");
        if (trace == null || !trace.matches("[A-Za-z0-9_-]{1,80}")) trace = UUID.randomUUID().toString();
        req.setAttribute("requestId", trace);
        res.setHeader("X-Instance-Id", instance); res.setHeader("X-Request-Id", trace);
        try { chain.doFilter(req, res); } finally {
            if (req.getRequestURI().startsWith("/api/"))
                log.info("HTTP instance={} trace={} {} {} status={}", instance, trace,
                    req.getMethod(), req.getRequestURI(), res.getStatus());
        }
    }
}
