package com.zjgsu.todoservice.dto;

import com.zjgsu.todoservice.model.Todo;
import jakarta.validation.constraints.NotBlank;

public final class TodoDtos {

  private TodoDtos() {}

  public record Create(@NotBlank String userId, @NotBlank String title) {}

  public record Update(@NotBlank String title, boolean completed) {}

  public record Response(String id, String userId, String title, boolean completed) {

    public static Response from(Todo todo) {
      return new Response(todo.getId(), todo.getUserId(), todo.getTitle(),
          todo.isCompleted());
    }
  }
}
