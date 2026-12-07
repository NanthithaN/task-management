package com.example.task_management.repository;

import com.example.task_management.model.User;
import java.util.List;
import java.util.Optional;

public interface UserRepository {

    User save(User user);

    List<User> findAll();

    Optional<User> findById(Long userId);

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean deleteById(Long userId);

    List<User> findByActiveTrue();

    boolean existsByUserIdAndActiveTrue(Long userId);

    boolean existsByUserIdAndActiveFalse(Long userId);
}
