
package com.example.task_management.controller;

import com.example.task_management.dto.CursorPageResponse;
import com.example.task_management.dto.TaskRequest;
import com.example.task_management.dto.TaskResponse;
import com.example.task_management.dto.TaskPatchRequest;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.service.IdempotentTaskCreationService;
import com.example.task_management.service.TaskService;
import org.springframework.web.bind.annotation.RequestHeader;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    private final IdempotentTaskCreationService idempotentTaskCreationService;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt",
            "updatedAt",
            "dueDate",
            "priority",
            "status",
            "title"
    );

    public TaskController(TaskService taskService, IdempotentTaskCreationService idempotentTaskCreationService) {
        this.taskService = taskService;
        this.idempotentTaskCreationService = idempotentTaskCreationService;
    }

    // Common pagination and sorting configuration
    private Pageable createPageable(
            int page,
            int size,
            String sortBy,
            String direction) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100");
        }

        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid sort field: " + sortBy);
        }

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Direction must be either ASC or DESC");
        }

        return PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sortBy)
        );
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody TaskRequest request
    ) {
        TaskResponse response =
                idempotentTaskCreationService.createTask(
                        idempotencyKey,
                        request
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all tasks with cursor pagination (newest first, optional status filter)
    @GetMapping
    public ResponseEntity<CursorPageResponse<TaskResponse>> getAllTasks(
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String after) {

        return ResponseEntity.ok(
                taskService.getTasksWithCursor(status, after, limit));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskResponse> getTaskById(
            @PathVariable Long id) {

        return ResponseEntity.ok(taskService.getTaskById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody TaskRequest request) {

        return ResponseEntity.ok(
                taskService.updateTask(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<TaskResponse> patchTask(
            @PathVariable Long id,
            @Valid @RequestBody TaskPatchRequest request) {

        return ResponseEntity.ok(
                taskService.patchTask(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long id) {

        taskService.deleteTask(id);

        return ResponseEntity.noContent().build();
    }

    // Filter by status
    @GetMapping("/status/{status}")
    public ResponseEntity<Page<TaskResponse>> getTasksByStatus(
            @PathVariable TaskStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Pageable pageable = createPageable(
                page, size, sortBy, direction);

        return ResponseEntity.ok(
                taskService.getTasksByStatus(status, pageable));
    }

    // Filter by priority
    @GetMapping("/priority/{priority}")
    public ResponseEntity<Page<TaskResponse>> getTasksByPriority(
            @PathVariable TaskPriority priority,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Pageable pageable = createPageable(
                page, size, sortBy, direction);

        return ResponseEntity.ok(
                taskService.getTasksByPriority(priority, pageable));
    }

    // Filter by assigned user
    @GetMapping("/assigned-to/{userId}")
    public ResponseEntity<Page<TaskResponse>> getTasksByAssignedTo(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Pageable pageable = createPageable(
                page, size, sortBy, direction);

        return ResponseEntity.ok(
                taskService.getTasksByAssignedTo(userId, pageable));
    }

    // Filter by assigning user
    @GetMapping("/assigned-by/{userId}")
    public ResponseEntity<Page<TaskResponse>> getTasksByAssignedBy(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Pageable pageable = createPageable(
                page, size, sortBy, direction);

        return ResponseEntity.ok(
                taskService.getTasksByAssignedBy(userId, pageable));
    }

    // Search using optional filters
    @GetMapping("/search")
    public ResponseEntity<Page<TaskResponse>> searchTasks(
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) Long assignedTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Pageable pageable = createPageable(
                page, size, sortBy, direction);

        return ResponseEntity.ok(
                taskService.searchTasks(
                        status, priority, assignedTo, pageable));
    }
}
