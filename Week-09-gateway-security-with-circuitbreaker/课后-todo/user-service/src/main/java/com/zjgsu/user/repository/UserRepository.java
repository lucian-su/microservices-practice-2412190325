package com.zjgsu.user.repository;

import com.zjgsu.user.model.User;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, String> {

  Optional<User> findByUsername(String username);

  Optional<User> findByIdAndDeletedFalse(String id);

  List<User> findByDeletedFalse();
}
