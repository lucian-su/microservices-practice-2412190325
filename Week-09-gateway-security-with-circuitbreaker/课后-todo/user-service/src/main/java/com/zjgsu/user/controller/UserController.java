package com.zjgsu.user.controller;

import com.zjgsu.user.dto.UserDtos;
import com.zjgsu.user.service.UserService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

  private final UserService users;

  public UserController(UserService users) {
    this.users = users;
  }

  @PostMapping
  public ResponseEntity<UserDtos.Response> create(@Valid @RequestBody UserDtos.Request request) {
    UserDtos.Response response = UserDtos.Response.from(
        users.create(request.username(), request.email()));
    return ResponseEntity.created(URI.create("/api/users/" + response.id())).body(response);
  }

  @GetMapping
  public List<UserDtos.Response> findAll() {
    return users.findAll().stream().map(UserDtos.Response::from).toList();
  }

  @GetMapping("/{id}")
  public UserDtos.Response findById(@PathVariable String id,
      @RequestParam(defaultValue = "false") boolean includeDeleted) {
    return UserDtos.Response.from(includeDeleted ? users.findRecord(id) : users.findById(id));
  }

  @PutMapping("/{id}")
  public UserDtos.Response update(@PathVariable String id,
      @Valid @RequestBody UserDtos.Request request) {
    return UserDtos.Response.from(users.update(id, request.username(), request.email()));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable String id) {
    users.deleteRestricted(id);
    return ResponseEntity.noContent().build();
  }
}
