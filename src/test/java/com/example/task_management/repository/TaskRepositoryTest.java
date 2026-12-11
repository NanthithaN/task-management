
package com.example.task_management.repository;

import com.example.task_management.model.Task;
import com.example.task_management.model.User;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.repository.jpa.JpaTaskRepositoryAdapter;
import com.example.task_management.repository.jpa.JpaUserRepositoryAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles({"postgres", "test"})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import({
        JpaTaskRepositoryAdapter.class,
        JpaUserRepositoryAdapter.class
})
class TaskRepositoryTest {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    private User createUser(String name) {
        User user = new User();
        user.setUserName(name);
        user.setEmail(name.toLowerCase() + UUID.randomUUID() + "@test.com");
        user.setPassword("password12345");
        user.setActive(true);

        return userRepository.save(user);
    }

    private Task createTask(
            User assignedTo,
            User assignedBy,
            String title,
            TaskStatus status,
            TaskPriority priority
    ) {
        Task task = new Task();
        task.setTitle(title);
        task.setDescription("Test description");
        task.setDueDate(LocalDate.now().plusDays(5));
        task.setAssignedTo(assignedTo);
        task.setAssignedBy(assignedBy);
        task.setStatus(status);
        task.setPriority(priority);

        return taskRepository.save(task);
    }

    @Test
    void saveTask_shouldGenerateIdAndSaveForeignKeys() {
        User assignedTo = createUser("assignee");
        User assignedBy = createUser("creator");

        Task task = createTask(
                assignedTo,
                assignedBy,
                "Complete API",
                TaskStatus.IN_PROGRESS,
                TaskPriority.HIGH
        );

        assertNotNull(task.getTaskId());

        Optional<Task> result = taskRepository.findById(task.getTaskId());

        assertTrue(result.isPresent());
        assertEquals(assignedTo.getUserId(),
                result.get().getAssignedTo().getUserId());
        assertEquals(assignedBy.getUserId(),
                result.get().getAssignedBy().getUserId());
    }

    @Test
    void findById_shouldReturnTaskWhenItExists() {
        User assignedTo = createUser("user1");
        User assignedBy = createUser("user2");

        Task savedTask = createTask(
                assignedTo,
                assignedBy,
                "Find this task",
                TaskStatus.IN_PROGRESS,
                TaskPriority.MEDIUM
        );

        Optional<Task> result = taskRepository.findById(savedTask.getTaskId());

        assertTrue(result.isPresent());
        assertEquals("Find this task", result.get().getTitle());
    }

    @Test
    void findByStatus_shouldReturnTasksWithMatchingStatus() {
        User assignedTo = createUser("statususer");
        User assignedBy = createUser("statuscreator");

        createTask(assignedTo, assignedBy, "Pending task",
                TaskStatus.IN_PROGRESS, TaskPriority.HIGH);

        createTask(assignedTo, assignedBy, "Completed task",
                TaskStatus.COMPLETED, TaskPriority.LOW);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Task> result =
                taskRepository.findByStatus(TaskStatus.IN_PROGRESS, pageable);

        assertFalse(result.isEmpty());
        assertTrue(result.getContent().stream()
                .allMatch(task -> task.getStatus() == TaskStatus.IN_PROGRESS));
    }

    @Test
    void findByPriority_shouldReturnTasksWithMatchingPriority() {
        User assignedTo = createUser("priorityuser");
        User assignedBy = createUser("prioritycreator");

        createTask(assignedTo, assignedBy, "High priority task",
                TaskStatus.IN_PROGRESS, TaskPriority.HIGH);

        createTask(assignedTo, assignedBy, "Low priority task",
                TaskStatus.IN_PROGRESS, TaskPriority.LOW);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Task> result =
                taskRepository.findByPriority(TaskPriority.HIGH, pageable);

        assertFalse(result.isEmpty());
        assertTrue(result.getContent().stream()
                .allMatch(task -> task.getPriority() == TaskPriority.HIGH));
    }

    @Test
    void findByAssignedTo_shouldReturnTasksAssignedToUser() {
        User assignedTo = createUser("assigneduser");
        User assignedBy = createUser("assigner");

        createTask(assignedTo, assignedBy, "Assigned task",
                TaskStatus.IN_PROGRESS, TaskPriority.HIGH);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Task> result =
                taskRepository.findByAssignedTo(
                        assignedTo.getUserId(), pageable);

        assertFalse(result.isEmpty());
        assertTrue(result.getContent().stream()
                .allMatch(task -> task.getAssignedTo().getUserId()
                        .equals(assignedTo.getUserId())));
    }

    @Test
    void findByAssignedBy_shouldReturnTasksCreatedByUser() {
        User assignedTo = createUser("taskowner");
        User assignedBy = createUser("taskcreator");

        createTask(assignedTo, assignedBy, "Created task",
                TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Task> result =
                taskRepository.findByAssignedBy(
                        assignedBy.getUserId(), pageable);

        assertFalse(result.isEmpty());
        assertTrue(result.getContent().stream()
                .allMatch(task -> task.getAssignedBy().getUserId()
                        .equals(assignedBy.getUserId())));
    }

    @Test
    void searchTasks_shouldApplyProvidedFilters() {
        User assignedTo = createUser("searchuser");
        User assignedBy = createUser("searchcreator");

        createTask(assignedTo, assignedBy, "Matching task",
                TaskStatus.IN_PROGRESS, TaskPriority.HIGH);

        createTask(assignedTo, assignedBy, "Different task",
                TaskStatus.COMPLETED, TaskPriority.LOW);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Task> result = taskRepository.searchTasks(
                TaskStatus.IN_PROGRESS,
                TaskPriority.HIGH,
                assignedTo.getUserId(),
                pageable
        );

        assertFalse(result.isEmpty());

        assertTrue(result.getContent().stream().allMatch(task ->
                task.getStatus() == TaskStatus.IN_PROGRESS
                        && task.getPriority() == TaskPriority.HIGH
                        && task.getAssignedTo().getUserId()
                        .equals(assignedTo.getUserId())
        ));
    }

    @Test
    void existsByAssignedToAndStatusIn_shouldReturnTrueForMatchingTask() {
        User assignedTo = createUser("activeassignee");
        User assignedBy = createUser("activecreator");

        createTask(assignedTo, assignedBy, "Pending task",
                TaskStatus.IN_PROGRESS, TaskPriority.HIGH);

        boolean result =
                taskRepository.existsByAssignedTo_UserIdAndStatusIn(
                        assignedTo.getUserId(),
                        List.of(TaskStatus.IN_PROGRESS, TaskStatus.IN_PROGRESS)
                );

        assertTrue(result);
    }

    @Test
    void existsByAssignedToOrAssignedBy_shouldReturnTrueWhenUserIsInvolved() {
        User assignedTo = createUser("involvedassignee");
        User assignedBy = createUser("involvedcreator");

        createTask(assignedTo, assignedBy, "Involved task",
                TaskStatus.COMPLETED, TaskPriority.MEDIUM);

        boolean result = taskRepository.existsByAssignedToOrAssignedBy(
                assignedTo.getUserId()
        );

        assertTrue(result);
    }

    @Test
    void existsByAssignedTo_shouldReturnTrueWhenUserHasAssignedTasks() {
        User assignedTo = createUser("assignedcheck");
        User assignedBy = createUser("assignedcheckcreator");

        createTask(assignedTo, assignedBy, "Assigned task",
                TaskStatus.IN_PROGRESS, TaskPriority.HIGH);

        assertTrue(taskRepository.existsByAssignedTo(
                assignedTo.getUserId()
        ));
    }

    @Test
    void existsByAssignedBy_shouldReturnTrueWhenUserCreatedTasks() {
        User assignedTo = createUser("createdcheckowner");
        User assignedBy = createUser("createdcheckcreator");

        createTask(assignedTo, assignedBy, "Created task",
                TaskStatus.IN_PROGRESS, TaskPriority.HIGH);

        assertTrue(taskRepository.existsByAssignedBy(
                assignedBy.getUserId()
        ));
    }

    @Test
    void deleteById_shouldDeleteTaskWhenItExists() {
        User assignedTo = createUser("deleteowner");
        User assignedBy = createUser("deletecreator");

        Task task = createTask(
                assignedTo,
                assignedBy,
                "Task to delete",
                TaskStatus.COMPLETED,
                TaskPriority.LOW
        );

        boolean result = taskRepository.deleteById(task.getTaskId());

        assertTrue(result);
        assertFalse(taskRepository.findById(task.getTaskId()).isPresent());
    }

    @Test
    void deleteById_shouldReturnFalseWhenTaskDoesNotExist() {
        boolean result = taskRepository.deleteById(-999L);

        assertFalse(result);
    }

    @Test
    void findAll_shouldReturnPaginatedTasks() {
        User assignedTo = createUser("paginationuser");
        User assignedBy = createUser("paginationcreator");

        createTask(
                assignedTo,
                assignedBy,
                "First task",
                TaskStatus.IN_PROGRESS,
                TaskPriority.HIGH
        );

        createTask(
                assignedTo,
                assignedBy,
                "Second task",
                TaskStatus.COMPLETED,
                TaskPriority.LOW
        );

        Pageable firstPageRequest = PageRequest.of(0, 1);

        Page<Task> firstPage =
                taskRepository.findAll(firstPageRequest);

        assertEquals(1, firstPage.getContent().size());
        assertEquals(2, firstPage.getTotalElements());
        assertEquals(2, firstPage.getTotalPages());
        assertTrue(firstPage.hasNext());

        Pageable secondPageRequest = PageRequest.of(1, 1);

        Page<Task> secondPage =
                taskRepository.findAll(secondPageRequest);

        assertEquals(1, secondPage.getContent().size());
        assertTrue(secondPage.hasPrevious());
    }

}
