package com.zjgsu.todoservice.model;

public record UserResponse(String id, String username, String email, boolean deleted) {}
