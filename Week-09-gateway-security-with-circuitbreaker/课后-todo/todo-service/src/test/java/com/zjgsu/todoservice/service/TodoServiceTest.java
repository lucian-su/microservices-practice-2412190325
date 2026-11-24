package com.zjgsu.todoservice.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.zjgsu.todoservice.model.Todo;
import com.zjgsu.todoservice.model.UserResponse;
import com.zjgsu.todoservice.repository.TodoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;

@SpringBootTest
class TodoServiceTest {
  @Autowired TodoService todos;
  @Autowired TodoRepository repository;
  @MockitoBean UserClient users;

  @BeforeEach
  void prepare() {
    repository.deleteAll();
  }

  @Test
  void createsAfterValidation() {
    when(users.findById("U1")).thenReturn(new UserResponse("U1", "alice", "a@b.com", false));
    Todo todo = todos.create("U1", "Study HTTP");
    assertEquals("U1", todo.getUserId());
    assertTrue(repository.existsById(todo.getId()));
  }

  @Test
  void invalidUserResponseDoesNotCreateTodos() {
    when(users.findById("U1")).thenReturn(new UserResponse("OTHER", null, null, false));
    assertThrows(ResourceAccessException.class, () -> todos.create("U1", "Study"));
    assertEquals(0, repository.count());
  }

  @Test
  void aDeletedUserCannotCreateTodos() {
    when(users.findById("U1")).thenReturn(new UserResponse("U1", null, null, true));
    assertThrows(IllegalStateException.class, () -> todos.create("U1", "Study"));
    assertEquals(0, repository.count());
  }

  @Test
  void unavailableUserDoesNotCreateTodos() {
    when(users.findById("U1")).thenThrow(new ResourceAccessException("unavailable"));
    assertThrows(ResourceAccessException.class, () -> todos.create("U1", "Study"));
    assertEquals(0, repository.count());
  }

  @Test
  void localRecordsRemainQueryableAfterAUserDisappears() {
    repository.save(new Todo("missing-user", "Historical record"));
    assertEquals(1, todos.findByUserId("missing-user").size());
    verifyNoInteractions(users);
  }

  @Test
  void bulkCleanupIsIdempotent() {
    repository.save(new Todo("U1", "First"));
    repository.save(new Todo("U2", "Keep"));
    todos.deleteByUserId("U1");
    todos.deleteByUserId("U1");
    assertTrue(todos.findByUserId("U1").isEmpty());
    assertEquals(1, repository.count());
    verifyNoInteractions(users);
  }
}
