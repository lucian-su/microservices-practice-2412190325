package com.zjgsu.todoservice.service;

import com.zjgsu.todoservice.model.UserResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;

@Component
public class UserServiceClient {

  private final UserClient client;

  public UserServiceClient(UserClient client) {
    this.client = client;
  }

  public UserResponse findById(String userId) {
    UserResponse user = client.findById(userId);
    if (user == null || !userId.equals(user.id())) {
      throw new ResourceAccessException("用户服务响应无效");
    }
    return user;
  }
}
