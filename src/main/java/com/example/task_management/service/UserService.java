package com.example.task_management.service;

import com.example.task_management.dto.UserRequest;
import com.example.task_management.dto.UserResponse;
import com.example.task_management.model.User;
import com.example.task_management.repository.UserRepository;
import com.example.task_management.exception.ResourceNotFoundException;
import com.example.task_management.exception.DuplicateResourceException;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    //Dependency injection
    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse createUser(UserRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException(
                    "An account with this email already exists."
            );
        }

        User user = new User();

        user.setUserName(request.getUserName());
        user.setEmail(request.getEmail());

        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        user.setRegDate(LocalDateTime.now());

        User savedUser = userRepository.save(user);

        return mapToResponse(savedUser);
    }

    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public UserResponse getUserById(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + userId
                ));

        return mapToResponse(user);
    }

    public UserResponse getUserByEmail(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with email: " + email
                ));

        return mapToResponse(user);
    }

    public UserResponse updateUser(Long userId, UserRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + userId
                ));

        if (userRepository.existsByEmail(request.getEmail())
                && !user.getEmail().equalsIgnoreCase(request.getEmail())) {

            throw new DuplicateResourceException(
                    "An account with this email already exists."
            );
        }

        user.setUserName(request.getUserName());
        user.setEmail(request.getEmail());

        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        User updatedUser = userRepository.save(user);

        return mapToResponse(updatedUser);
    }

    public void deleteUser(Long userId) {

        boolean deleted = userRepository.deleteById(userId);

        if (!deleted) {
            throw new ResourceNotFoundException(
                    "User not found with id: " + userId
            );
        }
    }

    // Convert User model into UserResponse DTO
    private UserResponse mapToResponse(User user) {

        return new UserResponse(
                user.getUserId(),
                user.getUserName(),
                user.getEmail(),
                user.getRegDate()
        );
    }
}
