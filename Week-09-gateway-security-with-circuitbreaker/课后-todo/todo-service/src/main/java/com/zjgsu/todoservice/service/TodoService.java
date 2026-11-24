package com.zjgsu.todoservice.service;

import com.zjgsu.todoservice.exception.ResourceNotFoundException;
import com.zjgsu.todoservice.model.Todo;
import com.zjgsu.todoservice.model.UserResponse;
import com.zjgsu.todoservice.repository.TodoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TodoService {

  private final TodoRepository repository;
  private final UserServiceClient users;

  public TodoService(TodoRepository repository, UserServiceClient users) {
    this.repository = repository;
    this.users = users;
  }

  public Todo create(String userId, String title) {
    UserResponse user = users.findById(userId);
    if (user.deleted()) {
      throw new IllegalStateException("用户已停用");
    }
    return repository.save(new Todo(userId, title));
  }

  public Todo findById(String id) {
    return repository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("待办事项不存在: " + id));
  }

  public List<Todo> findByUserId(String userId) {
    return repository.findByUserId(userId);
  }

  public List<Todo> findAll() {
    return repository.findAll();
  }

  public Todo update(String id, String title, boolean completed) {
    Todo todo = findById(id);
    todo.update(title, completed);
    return repository.save(todo);
  }

  public void delete(String id) {
    findById(id);
    repository.deleteById(id);
  }

  public void deleteByUserId(String userId) {
    repository.deleteByUserId(userId);
  }
}
