package com.zjgsu.user.config;

import com.zjgsu.user.model.Account;
import com.zjgsu.user.model.User;
import com.zjgsu.user.repository.AccountRepository;
import com.zjgsu.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class DemoAccounts {
  @Bean
  CommandLineRunner initializeAccounts(AccountRepository accounts, UserRepository users,
      @Value("${DEMO_USER_PASSWORD:}") String password) {
    return args -> {
      if (!password.isBlank() && accounts.findByUsername("user1").isEmpty()) {
        var user = users.findByUsername("user1")
            .orElseGet(() -> users.save(new User("user1", "user1@example.com")));
        accounts.save(new Account("user1", new BCryptPasswordEncoder().encode(password), "USER", user.getId()));
      }
    };
  }
}
