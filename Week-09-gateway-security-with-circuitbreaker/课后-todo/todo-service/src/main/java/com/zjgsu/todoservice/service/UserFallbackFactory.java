package com.zjgsu.todoservice.service;

import feign.FeignException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class UserFallbackFactory implements FallbackFactory<UserClient> {
  @Override
  public UserClient create(Throwable cause) {
    return id -> {
      if (cause instanceof FeignException.NotFound) {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");
      }
      throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "用户服务暂不可用");
    };
  }
}
