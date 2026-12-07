package com.example.task_management.repository.jpa;

import com.example.task_management.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;


public interface SpringDataUserRepository
        extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByActiveTrue();

    boolean existsByUserIdAndActiveTrue(Long userId);

    boolean existsByUserIdAndActiveFalse(Long userId);
}