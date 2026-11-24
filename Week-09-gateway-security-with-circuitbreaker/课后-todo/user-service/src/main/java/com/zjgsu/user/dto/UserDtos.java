package com.zjgsu.user.dto;

import com.zjgsu.user.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public final class UserDtos {

  private UserDtos() {}

  public record Request(@NotBlank String username, @NotBlank @Email String email) {}

  public record Response(String id, String username, String email, boolean deleted) {

    public static Response from(User user) {
      return new Response(user.getId(), user.getUsername(), user.getEmail(), user.isDeleted());
    }
  }
}
