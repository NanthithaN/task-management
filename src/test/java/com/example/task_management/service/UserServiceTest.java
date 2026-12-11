
package com.example.task_management.service;

import com.example.task_management.dto.UserRequest;
import com.example.task_management.dto.UserResponse;
import com.example.task_management.exception.BusinessRuleException;
import com.example.task_management.exception.DuplicateResourceException;
import com.example.task_management.exception.ResourceNotFoundException;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.model.User;
import com.example.task_management.repository.TaskRepository;
import com.example.task_management.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private UserService userService;

    private UserRequest createRequest() {
        UserRequest request = new UserRequest();
        request.setUserName("Nanthitha");
        request.setEmail("nanthitha@gmail.com");
        request.setPassword("Password@123");
        return request;
    }

    private User createUser() {
        return new User(
                1L,
                "Nanthitha",
                "nanthitha@gmail.com",
                "encodedPassword",
                LocalDateTime.now()
        );
    }

    // 1. CREATE USER - SUCCESS
    @Test
    void createUser_shouldCreateUserSuccessfully() {

        UserRequest request = createRequest();

        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(false);

        when(passwordEncoder.encode(request.getPassword()))
                .thenReturn("encodedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.createUser(request);

        assertNotNull(response);
        assertEquals("Nanthitha", response.getUserName());
        assertEquals("nanthitha@gmail.com", response.getEmail());

        verify(userRepository).existsByEmail(request.getEmail());
        verify(passwordEncoder).encode(request.getPassword());
        verify(userRepository).save(any(User.class));
    }

    // 2. CREATE USER - DUPLICATE EMAIL
    @Test
    void createUser_shouldThrowExceptionForDuplicateEmail() {

        UserRequest request = createRequest();

        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> userService.createUser(request)
        );

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder);
    }

    // 3. GET ALL USERS - NON EMPTY
    @Test
    void getAllUsers_shouldReturnUsers() {

        when(userRepository.findAll())
                .thenReturn(List.of(createUser()));

        List<UserResponse> response = userService.getAllUsers();

        assertEquals(1, response.size());
        assertEquals("Nanthitha", response.get(0).getUserName());
    }

    // 4. GET ALL USERS - EMPTY
    @Test
    void getAllUsers_shouldReturnEmptyList() {

        when(userRepository.findAll()).thenReturn(List.of());

        List<UserResponse> response = userService.getAllUsers();

        assertTrue(response.isEmpty());
    }

    // 5. GET USER BY ID - FOUND
    @Test
    void getUserById_shouldReturnUser() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createUser()));

        UserResponse response = userService.getUserById(1L);

        assertEquals(1L, response.getUserId());
        assertEquals("Nanthitha", response.getUserName());
    }

    // 6. GET USER BY ID - NOT FOUND
    @Test
    void getUserById_shouldThrowExceptionWhenNotFound() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.getUserById(1L)
        );
    }

    // 7. GET USER BY EMAIL - FOUND
    @Test
    void getUserByEmail_shouldReturnUser() {

        when(userRepository.findByEmail("nanthitha@gmail.com"))
                .thenReturn(Optional.of(createUser()));

        UserResponse response =
                userService.getUserByEmail("nanthitha@gmail.com");

        assertEquals("Nanthitha", response.getUserName());
        assertEquals("nanthitha@gmail.com", response.getEmail());
    }

    // 8. GET USER BY EMAIL - NOT FOUND
    @Test
    void getUserByEmail_shouldThrowExceptionWhenNotFound() {

        when(userRepository.findByEmail("unknown@gmail.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.getUserByEmail("unknown@gmail.com")
        );
    }

    // 9. UPDATE USER - SUCCESS
    @Test
    void updateUser_shouldUpdateSuccessfully() {

        User user = createUser();
        UserRequest request = createRequest();
        request.setUserName("UpdatedName");
        request.setEmail("updated@gmail.com");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByEmail("updated@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode(request.getPassword()))
                .thenReturn("newEncodedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.updateUser(1L, request);

        assertEquals("UpdatedName", response.getUserName());
        assertEquals("updated@gmail.com", response.getEmail());

        verify(userRepository).save(user);
        assertEquals("newEncodedPassword", user.getPassword());
    }

    // 10. UPDATE USER - DUPLICATE EMAIL
    @Test
    void updateUser_shouldRejectDuplicateEmail() {

        User user = createUser();

        UserRequest request = createRequest();
        request.setEmail("another@gmail.com");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByEmail("another@gmail.com"))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> userService.updateUser(1L, request)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    // 11. UPDATE USER - SAME EMAIL
    @Test
    void updateUser_shouldAllowSameEmailWithDifferentCase() {

        User user = createUser();

        UserRequest request = createRequest();
        request.setEmail("NANTHITHA@GMAIL.COM");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        // Important: Make the first condition TRUE
        when(userRepository.existsByEmail("NANTHITHA@GMAIL.COM"))
                .thenReturn(true);

        when(passwordEncoder.encode(request.getPassword()))
                .thenReturn("newEncodedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.updateUser(1L, request);

        assertEquals("NANTHITHA@GMAIL.COM", response.getEmail());

        verify(userRepository).existsByEmail("NANTHITHA@GMAIL.COM");
        verify(userRepository).save(user);
    }

    // 12. UPDATE USER - NOT FOUND
    @Test
    void updateUser_shouldThrowExceptionWhenUserNotFound() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.updateUser(1L, createRequest())
        );
    }

    // 13. SOFT DELETE - SUCCESS
    @Test
    void deleteUser_shouldDeactivateUserSuccessfully() {

        User user = createUser();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(taskRepository
                .existsByAssignedTo_UserIdAndStatusIn(
                        eq(1L),
                        anyList()
                ))
                .thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        userService.deleteUser(1L);

        assertFalse(user.isActive());

        verify(userRepository).save(user);
        verify(userRepository, never()).deleteById(anyLong());
    }

    // 14. SOFT DELETE - ACTIVE TASKS EXIST
    @Test
    void deleteUser_shouldRejectWhenActiveTasksExist() {

        User user = createUser();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(taskRepository
                .existsByAssignedTo_UserIdAndStatusIn(
                        eq(1L),
                        anyList()
                ))
                .thenReturn(true);

        assertThrows(
                BusinessRuleException.class,
                () -> userService.deleteUser(1L)
        );

        assertTrue(user.isActive());
        verify(userRepository, never()).save(any(User.class));
    }

    // 15. SOFT DELETE - ALREADY INACTIVE
    @Test
    void deleteUser_shouldRejectAlreadyInactiveUser() {

        User user = createUser();
        user.setActive(false);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        assertThrows(
                BusinessRuleException.class,
                () -> userService.deleteUser(1L)
        );

        verifyNoInteractions(taskRepository);
    }

    // 16. SOFT DELETE - USER NOT FOUND
    @Test
    void deleteUser_shouldThrowExceptionWhenUserNotFound() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.deleteUser(1L)
        );
    }

    // 17. PERMANENT DELETE - SUCCESS
    @Test
    void permanentlyDeleteUser_shouldDeleteInactiveUser() {

        User user = createUser();
        user.setActive(false);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(taskRepository.existsByAssignedToOrAssignedBy(1L))
                .thenReturn(false);

        when(userRepository.deleteById(1L))
                .thenReturn(true);

        userService.permanentlyDeleteUser(1L);

        verify(userRepository).deleteById(1L);
    }

    // 18. PERMANENT DELETE - ACTIVE USER
    @Test
    void permanentlyDeleteUser_shouldRejectActiveUser() {

        User user = createUser();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        assertThrows(
                BusinessRuleException.class,
                () -> userService.permanentlyDeleteUser(1L)
        );

        verify(userRepository, never()).deleteById(anyLong());
    }

    // 19. PERMANENT DELETE - ASSOCIATED TASKS
    @Test
    void permanentlyDeleteUser_shouldRejectUserWithAssociatedTasks() {

        User user = createUser();
        user.setActive(false);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(taskRepository.existsByAssignedToOrAssignedBy(1L))
                .thenReturn(true);

        assertThrows(
                BusinessRuleException.class,
                () -> userService.permanentlyDeleteUser(1L)
        );

        verify(userRepository, never()).deleteById(anyLong());
    }

    // 20. PERMANENT DELETE - USER NOT FOUND
    @Test
    void permanentlyDeleteUser_shouldThrowExceptionWhenUserNotFound() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.permanentlyDeleteUser(1L)
        );
    }

}
