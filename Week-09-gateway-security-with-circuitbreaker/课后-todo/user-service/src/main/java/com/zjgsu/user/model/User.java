package com.zjgsu.user.model;

import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "username"))
public class User {

  @Id
  private String id;

  @Column(nullable = false)
  private String username;

  @Column(nullable = false)
  private String email;

  @Column(nullable = false)
  private boolean deleted;

  protected User() {}

  public User(String username, String email) {
    this.id = UUID.randomUUID().toString();
    this.username = username;
    this.email = email;
  }

  public String getId() { return id; }
  public String getUsername() { return username; }
  public String getEmail() { return email; }
  public boolean isDeleted() { return deleted; }

  public void markDeleted() {
    deleted = true;
  }

  public void update(String username, String email) {
    this.username = username;
    this.email = email;
  }
}
