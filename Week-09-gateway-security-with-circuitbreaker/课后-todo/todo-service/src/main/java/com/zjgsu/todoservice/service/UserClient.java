package com.zjgsu.todoservice.service;

import com.zjgsu.todoservice.model.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", fallbackFactory = UserFallbackFactory.class)
public interface UserClient {
  @GetMapping("/api/users/{id}")
  UserResponse findById(@PathVariable("id") String id);
}
