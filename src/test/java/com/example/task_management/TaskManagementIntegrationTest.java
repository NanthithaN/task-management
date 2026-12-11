
package com.example.task_management;

import com.example.task_management.dto.UserRequest;
import com.example.task_management.dto.UserResponse;
import com.example.task_management.dto.TaskRequest;
import com.example.task_management.dto.TaskResponse;
import com.example.task_management.dto.TaskPatchRequest;

import com.example.task_management.exception.BusinessRuleException;
import com.example.task_management.exception.DuplicateResourceException;
import com.example.task_management.exception.ResourceNotFoundException;

import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;

import com.example.task_management.service.UserService;
import com.example.task_management.service.TaskService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles({"postgres", "test"})
@Transactional
class TaskManagementIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private TaskService taskService;

    // ==========================================
    // USER SERVICE INTEGRATION TESTS
    // ==========================================

    @Test
    void shouldCreateUser() {

        UserRequest request = createUserRequest();

        UserResponse response = userService.createUser(request);

        assertNotNull(response.getUserId());
        assertEquals(request.getUserName(), response.getUserName());
        assertEquals(request.getEmail(), response.getEmail());

        // Verify that the user can be retrieved
        UserResponse savedUser =
                userService.getUserById(response.getUserId());

        assertEquals(response.getUserId(), savedUser.getUserId());
    }

    @Test
    void shouldGetUserById() {

        UserResponse createdUser =
                userService.createUser(createUserRequest());

        UserResponse response =
                userService.getUserById(createdUser.getUserId());

        assertEquals(createdUser.getUserId(), response.getUserId());
        assertEquals(createdUser.getEmail(), response.getEmail());
    }

    @Test
    void shouldUpdateUser() {

        UserResponse createdUser =
                userService.createUser(createUserRequest());

        UserRequest updateRequest = createUserRequest();
        updateRequest.setUserName("UpdatedUser");

        UserResponse updatedUser =
                userService.updateUser(
                        createdUser.getUserId(),
                        updateRequest
                );

        assertEquals("UpdatedUser", updatedUser.getUserName());
        assertEquals(
                updateRequest.getEmail(),
                updatedUser.getEmail()
        );

        // Verify persisted update
        UserResponse retrievedUser =
                userService.getUserById(createdUser.getUserId());

        assertEquals("UpdatedUser", retrievedUser.getUserName());
    }

    @Test
    void shouldRejectDuplicateEmail() {

        UserRequest request = createUserRequest();

        userService.createUser(request);

        UserRequest duplicateRequest = createUserRequest();
        duplicateRequest.setEmail(request.getEmail());

        assertThrows(
                DuplicateResourceException.class,
                () -> userService.createUser(duplicateRequest)
        );
    }

    @Test
    void shouldRejectNonExistingUser() {

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.getUserById(-999L)
        );
    }

    @Test
    void shouldRejectUpdateWithDuplicateEmail() {

        UserResponse firstUser =
                userService.createUser(createUserRequest());

        UserResponse secondUser =
                userService.createUser(createUserRequest());

        UserRequest updateRequest = createUserRequest();
        updateRequest.setEmail(firstUser.getEmail());

        assertThrows(
                DuplicateResourceException.class,
                () -> userService.updateUser(
                        secondUser.getUserId(),
                        updateRequest
                )
        );
    }


    // ==========================================
    // TASK SERVICE INTEGRATION TESTS
    // ==========================================

    @Test
    void shouldCreateTask() {

        UserResponse creator =
                userService.createUser(createUserRequest());

        UserResponse assignee =
                userService.createUser(createUserRequest());

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                assignee.getUserId()
        );

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response.getTaskId());
        assertEquals(request.getTitle(), response.getTitle());
        assertEquals(creator.getUserId(), response.getAssignedBy());
        assertEquals(assignee.getUserId(), response.getAssignedTo());
        assertEquals(TaskStatus.NOT_STARTED, response.getStatus());

        // Verify task can be retrieved
        TaskResponse savedTask =
                taskService.getTaskById(response.getTaskId());

        assertEquals(response.getTaskId(), savedTask.getTaskId());
    }

    @Test
    void shouldUpdateTask() {

        UserResponse creator =
                userService.createUser(createUserRequest());

        UserResponse assignee =
                userService.createUser(createUserRequest());

        TaskResponse createdTask = taskService.createTask(
                createTaskRequest(
                        creator.getUserId(),
                        assignee.getUserId()
                )
        );

        TaskRequest updateRequest = createTaskRequest(
                creator.getUserId(),
                assignee.getUserId()
        );

        updateRequest.setTitle("Updated Integration Task");
        updateRequest.setStatus(TaskStatus.COMPLETED);

        TaskResponse updatedTask = taskService.updateTask(
                createdTask.getTaskId(),
                updateRequest
        );

        assertEquals(
                "Updated Integration Task",
                updatedTask.getTitle()
        );

        assertEquals(
                TaskStatus.COMPLETED,
                updatedTask.getStatus()
        );
    }

    @Test
    void shouldPatchTaskStatus() {

        UserResponse creator =
                userService.createUser(createUserRequest());

        UserResponse assignee =
                userService.createUser(createUserRequest());

        TaskResponse createdTask = taskService.createTask(
                createTaskRequest(
                        creator.getUserId(),
                        assignee.getUserId()
                )
        );

        TaskPatchRequest patchRequest = new TaskPatchRequest();
        patchRequest.setStatus(TaskStatus.IN_PROGRESS);

        TaskResponse patchedTask = taskService.patchTask(
                createdTask.getTaskId(),
                patchRequest
        );

        assertEquals(
                TaskStatus.IN_PROGRESS,
                patchedTask.getStatus()
        );

        // Other fields should remain unchanged
        assertEquals(
                createdTask.getTitle(),
                patchedTask.getTitle()
        );
    }

    @Test
    void shouldSearchTasksByStatus() {

        UserResponse creator =
                userService.createUser(createUserRequest());

        UserResponse assignee =
                userService.createUser(createUserRequest());

        TaskResponse task = taskService.createTask(
                createTaskRequest(
                        creator.getUserId(),
                        assignee.getUserId()
                )
        );

        Page<TaskResponse> result =
                taskService.getTasksByStatus(
                        TaskStatus.NOT_STARTED,
                        PageRequest.of(0, 20)
                );

        assertTrue(
                result.getContent().stream()
                        .anyMatch(t ->
                                t.getTaskId().equals(task.getTaskId())
                        )
        );
    }

    @Test
    void shouldSearchTasksByAssignedUser() {

        UserResponse creator =
                userService.createUser(createUserRequest());

        UserResponse assignee =
                userService.createUser(createUserRequest());

        TaskResponse task = taskService.createTask(
                createTaskRequest(
                        creator.getUserId(),
                        assignee.getUserId()
                )
        );

        Page<TaskResponse> result =
                taskService.getTasksByAssignedTo(
                        assignee.getUserId(),
                        PageRequest.of(0, 20)
                );

        assertTrue(
                result.getContent().stream()
                        .anyMatch(t ->
                                t.getTaskId().equals(task.getTaskId())
                        )
        );
    }

    @Test
    void shouldRejectTaskWithNonExistingAssignee() {

        UserResponse creator =
                userService.createUser(createUserRequest());

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                -999L
        );

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.createTask(request)
        );
    }

    @Test
    void shouldRejectTaskAssignmentToInactiveUser() {

        UserResponse creator =
                userService.createUser(createUserRequest());

        UserResponse assignee =
                userService.createUser(createUserRequest());

        // Deactivate the assignee
        userService.deleteUser(assignee.getUserId());

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                assignee.getUserId()
        );

        assertThrows(
                BusinessRuleException.class,
                () -> taskService.createTask(request)
        );
    }


    // ==========================================
    // USER DELETION BUSINESS RULE TESTS
    // ==========================================

    @Test
    void shouldRejectUserDeletionWithActiveTasks() {

        UserResponse creator =
                userService.createUser(createUserRequest());

        UserResponse assignee =
                userService.createUser(createUserRequest());

        // Create an active task for the assignee
        taskService.createTask(
                createTaskRequest(
                        creator.getUserId(),
                        assignee.getUserId()
                )
        );

        // Deletion should be rejected
        assertThrows(
                BusinessRuleException.class,
                () -> userService.deleteUser(assignee.getUserId())
        );

        // User should still exist
        UserResponse existingUser =
                userService.getUserById(assignee.getUserId());

        assertEquals(
                assignee.getUserId(),
                existingUser.getUserId()
        );
    }

    @Test
    void shouldAllowSoftDeletionWhenNoActiveTasksExist() {

        UserResponse user =
                userService.createUser(createUserRequest());

        // No active task assignments exist
        userService.deleteUser(user.getUserId());

        // The user record should still exist after soft deletion
        UserResponse retrievedUser =
                userService.getUserById(user.getUserId());

        assertEquals(user.getUserId(), retrievedUser.getUserId());

        // But an inactive user cannot receive a new task
        UserResponse creator =
                userService.createUser(createUserRequest());

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                user.getUserId()
        );

        assertThrows(
                BusinessRuleException.class,
                () -> taskService.createTask(request)
        );
    }

    @Test
    void shouldRejectPermanentDeletionWhenTaskHistoryExists() {

        UserResponse creator =
                userService.createUser(createUserRequest());

        UserResponse assignee =
                userService.createUser(createUserRequest());

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                assignee.getUserId()
        );

        request.setStatus(TaskStatus.COMPLETED);

        taskService.createTask(request);

        // Completed task does not block soft deletion
        userService.deleteUser(assignee.getUserId());

        // But historical task references prevent permanent deletion
        assertThrows(
                BusinessRuleException.class,
                () -> userService.permanentlyDeleteUser(
                        assignee.getUserId()
                )
        );
    }


    // ==========================================
    // REUSABLE TEST DATA METHODS
    // ==========================================

    private UserRequest createUserRequest() {

        UserRequest request = new UserRequest();

        String uniqueId = UUID.randomUUID().toString();

        request.setUserName("TestUser");
        request.setEmail("test_" + uniqueId + "@example.com");
        request.setPassword("Password@123");

        return request;
    }

    private TaskRequest createTaskRequest(
            Long assignedBy,
            Long assignedTo
    ) {

        TaskRequest request = new TaskRequest();

        request.setTitle("Integration Test Task");
        request.setDescription(
                "Testing service and repository integration"
        );
        request.setDueDate(LocalDate.now().plusDays(7));
        request.setAssignedTo(assignedTo);
        request.setAssignedBy(assignedBy);
        request.setPriority(TaskPriority.MEDIUM);
        request.setStatus(TaskStatus.NOT_STARTED);

        return request;
    }
}
