package com.example.task_management.repository.jpa;

import com.example.task_management.model.User;
import com.example.task_management.repository.UserRepository;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@Profile("postgres")
public class JpaUserRepositoryAdapter implements UserRepository {

    private final SpringDataUserRepository jpaRepository;

    public JpaUserRepositoryAdapter(
            SpringDataUserRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public User save(User user) {
        return jpaRepository.save(user);
    }

    @Override
    public List<User> findAll() {
        return jpaRepository.findAll();
    }

    @Override
    public Optional<User> findById(Long userId) {
        return jpaRepository.findById(userId);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpaRepository.findByEmailIgnoreCase(email);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpaRepository.existsByEmailIgnoreCase(email);
    }

    @Override
    public boolean deleteById(Long userId) {

        if (!jpaRepository.existsById(userId)) {
            return false;
        }

        jpaRepository.deleteById(userId);
        return true;
    }

    @Override
    public List<User> findByActiveTrue() {
        return jpaRepository.findByActiveTrue();
    }
    @Override
    public boolean existsByUserIdAndActiveTrue(Long userId) {
        return jpaRepository.existsByUserIdAndActiveTrue(userId);
    }

    @Override
    public boolean existsByUserIdAndActiveFalse(Long userId) {
        return jpaRepository.existsByUserIdAndActiveFalse(userId);
    }
}