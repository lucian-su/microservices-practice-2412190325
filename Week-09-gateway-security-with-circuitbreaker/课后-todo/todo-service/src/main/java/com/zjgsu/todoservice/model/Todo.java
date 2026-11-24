package com.zjgsu.todoservice.model;

import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "todos")
public class Todo {

  @Id
  private String id;

  @Column(name = "user_id", nullable = false)
  private String userId;

  @Column(nullable = false)
  private String title;
  private boolean completed;

  protected Todo() {}

  public Todo(String userId, String title) {
    this.id = UUID.randomUUID().toString();
    this.userId = userId;
    this.title = title;
  }

  public String getId() { return id; }
  public String getUserId() { return userId; }
  public String getTitle() { return title; }
  public boolean isCompleted() { return completed; }

  public void update(String title, boolean completed) {
    this.title = title;
    this.completed = completed;
  }
}
