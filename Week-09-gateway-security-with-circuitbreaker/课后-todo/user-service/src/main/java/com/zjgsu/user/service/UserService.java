package com.zjgsu.user.service;

import com.zjgsu.user.exception.ResourceNotFoundException;
import com.zjgsu.user.exception.SimulatedFailureException;
import com.zjgsu.user.model.User;
import com.zjgsu.user.repository.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {

  private final UserRepository repository;
  private final TodoServiceClient todos;

  public UserService(UserRepository repository, TodoServiceClient todos) {
    this.repository = repository;
    this.todos = todos;
  }

  public User create(String username, String email) {
    if (repository.findByUsername(username).isPresent()) {
      throw new IllegalStateException("用户名已存在");
    }
    return repository.save(new User(username, email));
  }

  public User findById(String id) {
    return repository.findByIdAndDeletedFalse(id)
        .orElseThrow(() -> new ResourceNotFoundException("用户不存在或已停用: " + id));
  }

  public User findRecord(String id) {
    return repository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("用户不存在: " + id));
  }

  public List<User> findAll() {
    return repository.findByDeletedFalse();
  }

  public User update(String id, String username, String email) {
    User user = findById(id);
    repository.findByUsername(username).ifPresent(existing -> {
      if (!existing.getId().equals(id)) {
        throw new IllegalStateException("用户名已存在");
      }
    });
    user.update(username, email);
    return repository.save(user);
  }

  public void deleteRestricted(String id) {
    User user = findById(id);
    if (!todos.findByUserId(id).isEmpty()) {
      throw new IllegalStateException("用户仍有待办，请先清理待办");
    }
    repository.delete(user);
  }

  public void deleteUnsafe(String id) {
    repository.delete(findRecord(id));
  }

  public void softDelete(String id) {
    User user = findRecord(id);
    user.markDeleted();
    repository.save(user);
  }

  public void deleteCascade(String id, boolean simulateFailure) {
    User user = findRecord(id);
    todos.deleteByUserId(id);
    repository.delete(user);
    if (simulateFailure) {
      throw new SimulatedFailureException("模拟本地失败：用户事务回滚，远端待办已清理");
    }
  }
}
