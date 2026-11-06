package com.zjgsu.scy.course.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.web.client.ResourceAccessException;

class ServiceLocatorTest {

  private final DiscoveryClient discovery = mock(DiscoveryClient.class);
  private final ServiceLocator services = new ServiceLocator(discovery);

  @Test
  void returnsTheCurrentInstanceUriInsteadOfKeepingAStartupAddress() {
    when(discovery.getInstances("catalog-service")).thenReturn(
        List.of(new DefaultServiceInstance("a", "catalog-service", "first", 8082, false)),
        List.of(new DefaultServiceInstance("b", "catalog-service", "second", 9082, false)));
    assertEquals("http://first:8082", services.baseUrl("catalog-service"));
    assertEquals("http://second:9082", services.baseUrl("catalog-service"));
  }

  @Test
  void emptyInstancesProduceAnExplicitDependencyError() {
    when(discovery.getInstances("catalog-service")).thenReturn(List.of());
    assertThrows(ResourceAccessException.class, () -> services.baseUrl("catalog-service"));
  }
}
