package com.zjgsu.todoservice.controller;

import com.zjgsu.todoservice.dto.TodoDtos;
import com.zjgsu.todoservice.service.TodoService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/todos")
public class TodoController {

  private final TodoService todos;

  public TodoController(TodoService todos) {
    this.todos = todos;
  }

  @PostMapping
  public ResponseEntity<TodoDtos.Response> create(@Valid @RequestBody TodoDtos.Create request) {
    TodoDtos.Response response = TodoDtos.Response.from(
        todos.create(request.userId(), request.title()));
    return ResponseEntity.created(URI.create("/api/todos/" + response.id())).body(response);
  }

  @GetMapping
  public List<TodoDtos.Response> findAll() {
    return todos.findAll().stream().map(TodoDtos.Response::from).toList();
  }

  @GetMapping("/{id}")
  public TodoDtos.Response findById(@PathVariable String id) {
    return TodoDtos.Response.from(todos.findById(id));
  }

  @GetMapping("/user/{userId}")
  public List<TodoDtos.Response> findByUser(@PathVariable String userId) {
    return todos.findByUserId(userId).stream().map(TodoDtos.Response::from).toList();
  }

  @PutMapping("/{id}")
  public TodoDtos.Response update(@PathVariable String id,
      @Valid @RequestBody TodoDtos.Update request) {
    return TodoDtos.Response.from(todos.update(id, request.title(), request.completed()));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable String id) {
    todos.delete(id);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/user/{userId}")
  public ResponseEntity<Void> deleteByUser(@PathVariable String userId) {
    todos.deleteByUserId(userId);
    return ResponseEntity.noContent().build();
  }
}
