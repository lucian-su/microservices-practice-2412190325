package com.zjgsu.user.service;

import java.util.List;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Component
public class TodoServiceClient {

  private final DiscoveryClient discovery;
  private final RestTemplate http;

  public TodoServiceClient(DiscoveryClient discovery, RestTemplate http) {
    this.discovery = discovery;
    this.http = http;
  }

  public List<?> findByUserId(String userId) {
    List<?> todos = http.getForObject(baseUrl() + "/api/todos/user/{id}", List.class, userId);
    if (todos == null) {
      throw new ResourceAccessException("无法确认待办记录，取消删除");
    }
    return todos;
  }

  public void deleteByUserId(String userId) {
    http.delete(baseUrl() + "/api/todos/user/{id}", userId);
  }

  private String baseUrl() {
    List<ServiceInstance> instances = discovery.getInstances("todo-service");
    if (instances.isEmpty()) {
      throw new ResourceAccessException("待办服务暂无可用实例");
    }
    return instances.getFirst().getUri().toString();
  }
}
