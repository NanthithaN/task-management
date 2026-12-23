
package com.example.task_management.service;

import com.example.task_management.dto.CursorPageResponse;
import com.example.task_management.dto.TaskPatchRequest;
import com.example.task_management.dto.TaskRequest;
import com.example.task_management.dto.TaskResponse;
import com.example.task_management.exception.BusinessRuleException;
import com.example.task_management.exception.ResourceNotFoundException;
import com.example.task_management.model.EmailJob;
import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.model.User;
import com.example.task_management.repository.EmailJobRepository;
import com.example.task_management.repository.TaskRepository;
import com.example.task_management.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailJobRepository emailJobRepository;

    @InjectMocks
    private TaskService taskService;

    @BeforeEach
    void authenticateAsOwner() {
        authenticateAs("2");
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String userId) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject(userId)
                .claim("iss", "task-management-api")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }

    private User createUser(Long id, boolean active) {
        User user = new User(
                id,
                "Nanthitha",
                "nanthitha" + id + "@gmail.com",
                "encodedPassword",
                LocalDateTime.now()
        );
        user.setActive(active);
        return user;
    }

    private Task createTask() {
        User assignedTo = createUser(1L, true);
        User assignedBy = createUser(2L, true);

        Task task = new Task();
        task.setTaskId(10L);
        task.setTitle("Complete API");
        task.setDescription("Complete Task Management API");
        task.setDueDate(LocalDate.now().plusDays(5));
        task.setAssignedTo(assignedTo);
        task.setAssignedBy(assignedBy);
        task.setPriority(TaskPriority.HIGH);
        task.setStatus(TaskStatus.NOT_STARTED);

        return task;
    }

    private TaskRequest createRequest() {
        TaskRequest request = new TaskRequest();
        request.setTitle("Complete API");
        request.setDescription("Complete Task Management API");
        request.setDueDate(LocalDate.now().plusDays(5));
        request.setAssignedTo(1L);
        request.setAssignedBy(2L);
        request.setPriority(TaskPriority.HIGH);
        request.setStatus(TaskStatus.NOT_STARTED);
        return request;
    }

    private TaskPatchRequest createPatchRequest() {
        TaskPatchRequest request = new TaskPatchRequest();
        request.setTitle("Updated API");
        request.setDescription("Updated description");
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setPriority(TaskPriority.MEDIUM);
        return request;
    }

    private Pageable pageable() {
        return PageRequest.of(0, 5);
    }

    // 1. CREATE TASK - SUCCESS
    @Test
    void createTask_shouldCreateTaskSuccessfully() {
        TaskRequest request = createRequest();

        User assignedTo = createUser(1L, true);
        User assignedBy = createUser(2L, true);

        when(userRepository.findById(1L)).thenReturn(Optional.of(assignedTo));
        when(userRepository.findById(2L)).thenReturn(Optional.of(assignedBy));
        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertEquals("Complete API", response.getTitle());
        assertEquals(TaskStatus.NOT_STARTED, response.getStatus());
        assertEquals(TaskPriority.HIGH, response.getPriority());

        verify(taskRepository).save(any(Task.class));
        verify(emailJobRepository).save(any(EmailJob.class));
    }

    // 2. CREATE TASK - ASSIGNEE NOT FOUND
    @Test
    void createTask_shouldThrowExceptionWhenAssigneeNotFound() {
        TaskRequest request = createRequest();

        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.createTask(request)
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // 3. CREATE TASK - ASSIGNER NOT FOUND
    @Test
    void createTask_shouldThrowExceptionWhenAssignerNotFound() {
        TaskRequest request = createRequest();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createUser(1L, true)));
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.createTask(request)
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // 4. CREATE TASK - INACTIVE ASSIGNEE
    @Test
    void createTask_shouldRejectInactiveAssignee() {
        TaskRequest request = createRequest();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createUser(1L, false)));

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(createUser(2L, true)));

        assertThrows(
                BusinessRuleException.class,
                () -> taskService.createTask(request)
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // 5. GET ALL TASKS
    @Test
    void getAllTasks_shouldReturnTasks() {
        Task task = createTask();

        when(taskRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(task)));

        Page<TaskResponse> response = taskService.getAllTasks(pageable());

        assertEquals(1, response.getTotalElements());
        assertEquals("Complete API", response.getContent().get(0).getTitle());
    }

    // 6. GET ALL TASKS - EMPTY
    @Test
    void getAllTasks_shouldReturnEmptyPage() {
        when(taskRepository.findAll(any(Pageable.class)))
                .thenReturn(Page.empty());

        Page<TaskResponse> response = taskService.getAllTasks(pageable());

        assertTrue(response.isEmpty());
    }

    // 7. GET TASK BY ID - FOUND
    @Test
    void getTaskById_shouldReturnTask() {
        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(createTask()));

        TaskResponse response = taskService.getTaskById(10L);

        assertEquals(10L, response.getTaskId());
        assertEquals("Complete API", response.getTitle());
    }

    // 8. GET TASK BY ID - NOT FOUND
    @Test
    void getTaskById_shouldThrowExceptionWhenNotFound() {
        when(taskRepository.findById(10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.getTaskById(10L)
        );
    }

    // 9. UPDATE TASK - SUCCESS
    @Test
    void updateTask_shouldUpdateSuccessfully() {
        Task task = createTask();
        TaskRequest request = createRequest();
        request.setTitle("Updated Task");
        request.setStatus(TaskStatus.IN_PROGRESS);

        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(task));
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createUser(1L, true)));
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(createUser(2L, true)));
        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.updateTask(10L, request);

        assertEquals("Updated Task", response.getTitle());
        assertEquals(TaskStatus.IN_PROGRESS, response.getStatus());
        verify(taskRepository).save(task);
    }

    // 10. UPDATE TASK - NOT FOUND
    @Test
    void updateTask_shouldThrowExceptionWhenTaskNotFound() {
        when(taskRepository.findById(10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.updateTask(10L, createRequest())
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // 11. UPDATE TASK - INACTIVE ASSIGNEE
    @Test
    void updateTask_shouldRejectInactiveAssignee() {

        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(createTask()));

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createUser(1L, false)));

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(createUser(2L, true)));

        assertThrows(
                BusinessRuleException.class,
                () -> taskService.updateTask(10L, createRequest())
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // 12. DELETE TASK - SUCCESS
    @Test
    void deleteTask_shouldDeleteSuccessfully() {
        when(taskRepository.findById(10L)).thenReturn(Optional.of(createTask()));
        when(taskRepository.deleteById(10L)).thenReturn(true);

        assertDoesNotThrow(() -> taskService.deleteTask(10L));

        verify(taskRepository).deleteById(10L);
    }

    // 13. DELETE TASK - NOT FOUND
    @Test
    void deleteTask_shouldThrowExceptionWhenTaskNotFound() {
        when(taskRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.deleteTask(10L)
        );
    }

    @Test
    void updateTask_shouldThrowForbiddenWhenNotOwner() {
        authenticateAs("999");
        when(taskRepository.findById(10L)).thenReturn(Optional.of(createTask()));

        assertThrows(
                AccessDeniedException.class,
                () -> taskService.updateTask(10L, createRequest())
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void deleteTask_shouldThrowForbiddenWhenNotOwner() {
        authenticateAs("999");
        when(taskRepository.findById(10L)).thenReturn(Optional.of(createTask()));

        assertThrows(
                AccessDeniedException.class,
                () -> taskService.deleteTask(10L)
        );

        verify(taskRepository, never()).deleteById(anyLong());
    }

    @Test
    void getTasksWithCursor_shouldCapLimitAt100AndReturnNextCursor() {
        Task t1 = createTask();
        t1.setTaskId(10L);
        Task t2 = createTask();
        t2.setTaskId(9L);

        when(taskRepository.findTasksWithCursor(eq(TaskStatus.NOT_STARTED), eq(20L), any(Pageable.class)))
                .thenReturn(List.of(t1, t2));

        CursorPageResponse<TaskResponse> page = taskService.getTasksWithCursor(TaskStatus.NOT_STARTED, "20", 1);

        assertEquals(1, page.getItems().size());
        assertEquals(10L, page.getItems().get(0).getTaskId());
        assertEquals("10", page.getNextCursor());

        when(taskRepository.findTasksWithCursor(isNull(), isNull(), eq(PageRequest.of(0, 101))))
                .thenReturn(List.of(t1));

        CursorPageResponse<TaskResponse> capped = taskService.getTasksWithCursor(null, null, 500);
        assertEquals(1, capped.getItems().size());
        assertNull(capped.getNextCursor());
    }

    // 14. GET TASKS BY STATUS
    @Test
    void getTasksByStatus_shouldReturnMatchingTasks() {
        Task task = createTask();

        when(taskRepository.findByStatus(
                eq(TaskStatus.NOT_STARTED), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(task)));

        Page<TaskResponse> response =
                taskService.getTasksByStatus(TaskStatus.NOT_STARTED, pageable());

        assertEquals(1, response.getTotalElements());
        assertEquals(TaskStatus.NOT_STARTED,
                response.getContent().get(0).getStatus());
    }

    // 15. GET TASKS BY PRIORITY
    @Test
    void getTasksByPriority_shouldReturnMatchingTasks() {
        Task task = createTask();

        when(taskRepository.findByPriority(
                eq(TaskPriority.HIGH), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(task)));

        Page<TaskResponse> response =
                taskService.getTasksByPriority(TaskPriority.HIGH, pageable());

        assertEquals(1, response.getTotalElements());
        assertEquals(TaskPriority.HIGH,
                response.getContent().get(0).getPriority());
    }

    // 16. GET TASKS BY ASSIGNED TO
    @Test
    void getTasksByAssignedTo_shouldReturnTasks() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createUser(1L, true)));
        when(taskRepository.findByAssignedTo(1L, pageable()))
                .thenReturn(new PageImpl<>(List.of(createTask())));

        Page<TaskResponse> response =
                taskService.getTasksByAssignedTo(1L, pageable());

        assertEquals(1, response.getTotalElements());
    }

    // 17. GET TASKS BY ASSIGNED TO - USER NOT FOUND
    @Test
    void getTasksByAssignedTo_shouldThrowExceptionWhenUserNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.getTasksByAssignedTo(1L, pageable())
        );

        verify(taskRepository, never())
                .findByAssignedTo(anyLong(), any(Pageable.class));
    }

    // 18. GET TASKS BY ASSIGNED BY
    @Test
    void getTasksByAssignedBy_shouldReturnTasks() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(createUser(2L, true)));
        when(taskRepository.findByAssignedBy(2L, pageable()))
                .thenReturn(new PageImpl<>(List.of(createTask())));

        Page<TaskResponse> response =
                taskService.getTasksByAssignedBy(2L, pageable());

        assertEquals(1, response.getTotalElements());
    }

    // 19. GET TASKS BY ASSIGNED BY - USER NOT FOUND
    @Test
    void getTasksByAssignedBy_shouldThrowExceptionWhenUserNotFound() {
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.getTasksByAssignedBy(2L, pageable())
        );

        verify(taskRepository, never())
                .findByAssignedBy(anyLong(), any(Pageable.class));
    }

    // 20. SEARCH TASKS - WITH ASSIGNEE FILTER
    @Test
    void searchTasks_shouldReturnMatchingTasks() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createUser(1L, true)));
        when(taskRepository.searchTasks(
                eq(TaskStatus.NOT_STARTED),
                eq(TaskPriority.HIGH),
                eq(1L),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(createTask())));

        Page<TaskResponse> response = taskService.searchTasks(
                TaskStatus.NOT_STARTED,
                TaskPriority.HIGH,
                1L,
                pageable()
        );

        assertEquals(1, response.getTotalElements());
    }

    // 21. SEARCH TASKS - WITHOUT ASSIGNEE FILTER
    @Test
    void searchTasks_shouldWorkWithoutAssigneeFilter() {
        when(taskRepository.searchTasks(
                isNull(),
                isNull(),
                isNull(),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(createTask())));

        Page<TaskResponse> response = taskService.searchTasks(
                null, null, null, pageable()
        );

        assertEquals(1, response.getTotalElements());
    }

    // 22. SEARCH TASKS - ASSIGNEE NOT FOUND
    @Test
    void searchTasks_shouldThrowExceptionWhenAssigneeNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.searchTasks(
                        null, null, 1L, pageable()
                )
        );

        verify(taskRepository, never()).searchTasks(
                any(), any(), any(), any(Pageable.class)
        );
    }

    // 23. PATCH TASK - SUCCESS
    @Test
    void patchTask_shouldUpdateProvidedFields() {
        Task task = createTask();

        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response =
                taskService.patchTask(10L, createPatchRequest());

        assertEquals("Updated API", response.getTitle());
        assertEquals("Updated description", response.getDescription());
        assertEquals(TaskStatus.IN_PROGRESS, response.getStatus());
        assertEquals(TaskPriority.MEDIUM, response.getPriority());

        verify(taskRepository).save(task);
    }

    // 24. PATCH TASK - NOT FOUND
    @Test
    void patchTask_shouldThrowExceptionWhenTaskNotFound() {
        when(taskRepository.findById(10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.patchTask(10L, createPatchRequest())
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // 25. PATCH TASK - UPDATE ASSIGNEE
    @Test
    void patchTask_shouldUpdateAssignee() {
        Task task = createTask();
        TaskPatchRequest request = new TaskPatchRequest();
        request.setAssignedTo(3L);

        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(task));
        when(userRepository.findById(3L))
                .thenReturn(Optional.of(createUser(3L, true)));
        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.patchTask(10L, request);

        assertEquals(3L, response.getAssignedTo());
        verify(taskRepository).save(task);
    }

    // 26. PATCH TASK - ASSIGNEE NOT FOUND
    @Test
    void patchTask_shouldThrowExceptionWhenAssigneeNotFound() {
        TaskPatchRequest request = new TaskPatchRequest();
        request.setAssignedTo(3L);

        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(createTask()));
        when(userRepository.findById(3L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.patchTask(10L, request)
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // 27. PATCH TASK - INACTIVE ASSIGNEE
    @Test
    void patchTask_shouldRejectInactiveAssignee() {
        TaskPatchRequest request = new TaskPatchRequest();
        request.setAssignedTo(3L);

        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(createTask()));
        when(userRepository.findById(3L))
                .thenReturn(Optional.of(createUser(3L, false)));

        assertThrows(
                BusinessRuleException.class,
                () -> taskService.patchTask(10L, request)
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // 28. PATCH TASK - UPDATE ASSIGNER
    @Test
    void patchTask_shouldUpdateAssigner() {
        Task task = createTask();
        TaskPatchRequest request = new TaskPatchRequest();
        request.setAssignedBy(4L);

        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(task));

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.patchTask(10L, request);

        assertNotNull(response);
        assertEquals(2L, response.getAssignedBy());

        verify(taskRepository).save(task);
    }
}
