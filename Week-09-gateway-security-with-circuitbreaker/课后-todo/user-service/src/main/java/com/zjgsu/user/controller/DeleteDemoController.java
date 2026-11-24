package com.zjgsu.user.controller;

import com.zjgsu.user.service.UserService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Profile("demo")
@RestController
@RequestMapping("/demo/users")
public class DeleteDemoController {

  private final UserService users;

  public DeleteDemoController(UserService users) {
    this.users = users;
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable String id, @RequestParam String strategy) {
    switch (strategy) {
      case "unsafe" -> users.deleteUnsafe(id);
      case "restrict" -> users.deleteRestricted(id);
      case "soft" -> users.softDelete(id);
      case "cascade" -> users.deleteCascade(id, false);
      case "cascade-failure" -> users.deleteCascade(id, true);
      default -> throw new IllegalArgumentException("Unknown deletion strategy: " + strategy);
    }
    return ResponseEntity.noContent().build();
  }
}
