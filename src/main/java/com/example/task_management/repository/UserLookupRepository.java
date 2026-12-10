
package com.example.task_management.repository;

import com.example.task_management.model.User;

import java.util.Optional;

public interface UserLookupRepository {

    Optional<User> findById(Long userId);
}
