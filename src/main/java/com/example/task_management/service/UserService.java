package com.example.task_management.service;

import com.example.task_management.dto.UserRequest;
import com.example.task_management.dto.UserResponse;
import com.example.task_management.exception.BusinessRuleException;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.model.User;
import com.example.task_management.repository.TaskRepository;
import com.example.task_management.repository.UserRepository;
import com.example.task_management.exception.ResourceNotFoundException;
import com.example.task_management.exception.DuplicateResourceException;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TaskRepository taskRepository;
    //Dependency injection
    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            TaskRepository taskRepository) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.taskRepository=taskRepository;
    }

    @Transactional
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

    @Transactional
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

    @Transactional
    public void deleteUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (!user.isActive()) {
            throw new BusinessRuleException("User is already inactive");
        }

        boolean hasActiveTasks =
                taskRepository.existsByAssignedTo_UserIdAndStatusIn(
                        userId,
                        List.of(TaskStatus.NOT_STARTED, TaskStatus.IN_PROGRESS)
                );

        if (hasActiveTasks) {
            throw new BusinessRuleException(
                    "Cannot deactivate user. Reassign or complete their not started and in-progress tasks first."
            );
        }

        user.setActive(false);
        userRepository.save(user);
    }

    @Transactional
    public void permanentlyDeleteUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (user.isActive()) {
            throw new BusinessRuleException(
                    "Only inactive users can be permanently deleted"
            );
        }

        boolean hasTasks =
                taskRepository.existsByAssignedToOrAssignedBy(userId);

        if (hasTasks) {
            throw new BusinessRuleException(
                    "Cannot permanently delete user because task records are associated with them"
            );
        }

        userRepository.deleteById(userId);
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
