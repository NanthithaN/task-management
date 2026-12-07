package com.example.task_management.repository.impl;

import com.example.task_management.model.User;
import com.example.task_management.repository.UserRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.context.annotation.Profile;
@Repository
@Profile("memory")
public class InMemoryUserRepository implements UserRepository {

    private final List<User> users = new ArrayList<>();

    private final AtomicInteger userIdCounter = new AtomicInteger(0);

    @Override
    public synchronized User save(User user) {

        if (user.getUserId() == null) {
            user.setUserId((long) userIdCounter.incrementAndGet());
            users.add(user);
        } else {
            for (int i = 0; i < users.size(); i++) {
                if (users.get(i).getUserId().equals(user.getUserId())) {
                    users.set(i, user);
                    return user;
                }
            }
            users.add(user);
        }

        return user;
    }

    @Override
    public synchronized List<User> findAll() {
        return new ArrayList<>(users);
    }

    @Override
    public synchronized Optional<User> findById(Long userId) {
        return users.stream()
                .filter(user -> user.getUserId().equals(userId))
                .findFirst();
    }

    @Override
    public synchronized Optional<User> findByEmail(String email) {
        return users.stream()
                .filter(user -> user.getEmail().equalsIgnoreCase(email))
                .findFirst();
    }

    @Override
    public synchronized boolean existsByEmail(String email) {
        return users.stream()
                .anyMatch(user -> user.getEmail().equalsIgnoreCase(email));
    }


    @Override
    public synchronized List<User> findByActiveTrue() {
        return users.stream()
                .filter(User::isActive)
                .toList();
    }
    @Override
    public synchronized boolean existsByUserIdAndActiveTrue(Long userId) {
        return users.stream()
                .anyMatch(user ->
                        user.getUserId().equals(userId) && user.isActive()
                );
    }

    @Override
    public synchronized boolean deleteById(Long userId) {
        return users.removeIf(user -> user.getUserId().equals(userId));
    }

    @Override
    public synchronized boolean existsByUserIdAndActiveFalse(Long userId) {
        return users.stream()
                .anyMatch(user ->
                        user.getUserId().equals(userId) && !user.isActive()
                );
    }
}
