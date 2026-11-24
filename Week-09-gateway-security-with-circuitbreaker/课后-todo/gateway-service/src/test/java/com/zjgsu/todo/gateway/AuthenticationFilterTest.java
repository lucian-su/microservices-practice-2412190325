package com.zjgsu.todo.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

class AuthenticationFilterTest {
  private final byte[] bytes = "0123456789012345678901234567890101234567890123456789012345678901"
      .getBytes(StandardCharsets.UTF_8);
  private final AuthenticationFilter filter = new AuthenticationFilter(Base64.getEncoder().encodeToString(bytes));

  private String token(String role, Instant expiration) {
    return Jwts.builder().subject("12").claim("username", "user1").claim("role", role)
        .expiration(Date.from(expiration)).signWith(Keys.hmacShaKeyFor(bytes), Jwts.SIG.HS512).compact();
  }

  @Test
  void requiresValidToken() {
    var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/users"));
    filter.filter(exchange, ignored -> Mono.empty()).block();
    assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());

    var expired = MockServerWebExchange.from(MockServerHttpRequest.get("/api/users")
        .header("Authorization", "Bearer " + token("USER", Instant.now().minusSeconds(60))));
    filter.filter(expired, ignored -> Mono.empty()).block();
    assertEquals(HttpStatus.UNAUTHORIZED, expired.getResponse().getStatusCode());
  }

  @Test
  void rejectsNonUserCreatingTodo() {
    var exchange = MockServerWebExchange.from(MockServerHttpRequest.method(HttpMethod.POST, "/api/todos")
        .header("Authorization", "Bearer " + token("ADMIN", Instant.now().plusSeconds(60))));
    filter.filter(exchange, ignored -> Mono.empty()).block();
    assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
  }

  @Test
  void replacesUntrustedIdentityHeaders() {
    var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/users")
        .header("Authorization", "Bearer " + token("USER", Instant.now().plusSeconds(60)))
        .header("X-User-Role", "ADMIN").header("X-Owner-Id", "forged"));
    filter.filter(exchange, forwarded -> {
      assertEquals("USER", forwarded.getRequest().getHeaders().getFirst("X-User-Role"));
      assertNull(forwarded.getRequest().getHeaders().getFirst("X-Owner-Id"));
      return Mono.empty();
    }).block();
  }
}
