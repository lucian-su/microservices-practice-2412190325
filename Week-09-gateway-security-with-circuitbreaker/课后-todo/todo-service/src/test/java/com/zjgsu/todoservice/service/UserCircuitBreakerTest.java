package com.zjgsu.todoservice.service;

import static org.junit.jupiter.api.Assertions.*;

import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties = {
    "spring.config.import=file:src/main/resources/application.yml",
    "spring.datasource.url=jdbc:h2:mem:todo;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "resilience4j.circuitbreaker.instances.UserClientfindByIdString.wait-duration-in-open-state=200ms"
})
class UserCircuitBreakerTest {
  private static final AtomicInteger responseStatus = new AtomicInteger();
  private static final AtomicInteger calls = new AtomicInteger();
  private static final HttpServer server = startServer();

  @Autowired UserClient client;
  @Autowired CircuitBreakerRegistry registry;

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry properties) {
    properties.add("spring.cloud.openfeign.client.config.user-service.url",
        () -> "http://localhost:" + server.getAddress().getPort());
  }

  private static HttpServer startServer() {
    try {
      HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      server.createContext("/api/users", exchange -> {
        calls.incrementAndGet();
        byte[] body = "{\"id\":\"U1\",\"username\":\"alice\",\"email\":\"a@b.com\",\"deleted\":false}"
            .getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(responseStatus.get(), body.length);
        try (var output = exchange.getResponseBody()) {
          output.write(body);
        }
      });
      server.start();
      return server;
    } catch (IOException ex) {
      throw new IllegalStateException(ex);
    }
  }

  @BeforeEach
  void reset() {
    registry.find("UserClientfindByIdString").ifPresent(CircuitBreaker::reset);
    calls.set(0);
  }

  @AfterAll
  static void stopServer() {
    server.stop(0);
  }

  @Test
  void notFoundIsNotCountedAsServiceFailure() {
    responseStatus.set(404);
    for (int i = 0; i < 6; i++) {
      var error = assertThrows(ResponseStatusException.class, () -> client.findById("missing"));
      assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }
    CircuitBreaker breaker = registry.circuitBreaker("UserClientfindByIdString");
    assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
    assertEquals(0, breaker.getMetrics().getNumberOfFailedCalls());
    assertEquals(6, calls.get());
  }

  @Test
  void unavailableServiceOpensAndThenRecovers() throws InterruptedException {
    responseStatus.set(503);
    for (int i = 0; i < 5; i++) {
      var error = assertThrows(ResponseStatusException.class, () -> client.findById("U1"));
      assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
    }
    CircuitBreaker breaker = registry.circuitBreaker("UserClientfindByIdString");
    assertEquals(CircuitBreaker.State.OPEN, breaker.getState());
    assertThrows(ResponseStatusException.class, () -> client.findById("U1"));
    assertEquals(5, calls.get());

    responseStatus.set(200);
    Thread.sleep(250);
    for (int i = 0; i < 3; i++) {
      assertEquals("U1", client.findById("U1").id());
    }
    assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
  }
}
