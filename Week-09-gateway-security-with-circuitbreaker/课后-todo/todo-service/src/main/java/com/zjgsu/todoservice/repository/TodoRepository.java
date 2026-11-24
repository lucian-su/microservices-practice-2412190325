package com.zjgsu.todoservice.repository;

import com.zjgsu.todoservice.model.Todo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TodoRepository extends JpaRepository<Todo, String> {

  List<Todo> findByUserId(String userId);

  long deleteByUserId(String userId);
}
