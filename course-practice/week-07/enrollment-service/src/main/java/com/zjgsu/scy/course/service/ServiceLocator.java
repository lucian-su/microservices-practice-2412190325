package com.zjgsu.scy.course.service;

import java.util.List;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;

@Component
public class ServiceLocator {

  private final DiscoveryClient discovery;

  public ServiceLocator(DiscoveryClient discovery) {
    this.discovery = discovery;
  }

  public String baseUrl(String serviceName) {
    List<ServiceInstance> instances = discovery.getInstances(serviceName);
    if (instances.isEmpty()) {
      throw new ResourceAccessException("服务暂无可用实例: " + serviceName);
    }
    return instances.getFirst().getUri().toString();
  }
}
