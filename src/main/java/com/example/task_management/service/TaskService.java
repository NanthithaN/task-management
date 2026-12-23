package com.example.task_management.service;

import com.example.task_management.dto.CursorPageResponse;
import com.example.task_management.dto.TaskPatchRequest;
import com.example.task_management.dto.TaskRequest;
import com.example.task_management.dto.TaskResponse;
import com.example.task_management.exception.BusinessRuleException;
import com.example.task_management.exception.ResourceNotFoundException;
import com.example.task_management.model.EmailJob;
import com.example.task_management.model.EmailJobStatus;
import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.model.User;
import com.example.task_management.repository.EmailJobRepository;
import com.example.task_management.repository.TaskRepository;
import com.example.task_management.repository.UserLookupRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TaskService {

    private static final int DEFAULT_CURSOR_LIMIT = 20;
    private static final int MAX_CURSOR_LIMIT = 100;

    private final TaskRepository taskRepository;
    private final UserLookupRepository userLookupRepository;
    private final EmailJobRepository emailJobRepository;

    public TaskService(
            TaskRepository taskRepository,
            UserLookupRepository userLookupRepository,
            EmailJobRepository emailJobRepository
    ) {
        this.taskRepository = taskRepository;
        this.userLookupRepository = userLookupRepository;
        this.emailJobRepository = emailJobRepository;
    }

    // Create a new task and enqueue its email notification job in the same transaction (outbox pattern)
    @Transactional
    public TaskResponse createTask(TaskRequest request) {

        Task task = new Task();

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setDueDate(request.getDueDate());

        User assignedTo = findUserOrThrow(request.getAssignedTo());
        User assignedBy = findUserOrThrow(request.getAssignedBy());

        validateAssignee(assignedTo);

        task.setAssignedTo(assignedTo);
        task.setAssignedBy(assignedBy);
        task.setPriority(request.getPriority());
        task.setStatus(request.getStatus());

        Task savedTask = taskRepository.save(task);

        EmailJob emailJob = new EmailJob();
        emailJob.setTaskId(savedTask.getTaskId());
        emailJob.setRecipientEmail(assignedTo.getEmail());
        emailJob.setSubject("New Task Assigned: " + savedTask.getTitle());
        emailJob.setBody("Hello " + assignedTo.getUserName()
                + ", you have been assigned task #" + savedTask.getTaskId()
                + ": " + savedTask.getTitle());
        emailJob.setStatus(EmailJobStatus.PENDING);
        emailJob.setAttempts(0);
        emailJob.setNextAttemptAt(LocalDateTime.now());
        emailJobRepository.save(emailJob);

        return mapToResponse(savedTask);
    }

    // Get all tasks with cursor pagination (newest first by id DESC)
    @Transactional(readOnly = true)
    public CursorPageResponse<TaskResponse> getTasksWithCursor(
            TaskStatus status,
            String after,
            int limit
    ) {
        if (limit < 1) {
            throw new IllegalArgumentException("Limit must be at least 1");
        }

        int effectiveLimit = Math.min(limit, MAX_CURSOR_LIMIT);
        Long afterId = parseCursor(after);

        Pageable pageable = PageRequest.of(0, effectiveLimit + 1);
        List<Task> tasks = taskRepository.findTasksWithCursor(status, afterId, pageable);

        boolean hasMore = tasks.size() > effectiveLimit;
        List<Task> pageItems = hasMore ? tasks.subList(0, effectiveLimit) : tasks;

        List<TaskResponse> items = pageItems.stream()
                .map(this::mapToResponse)
                .toList();

        String nextCursor = (hasMore && !pageItems.isEmpty())
                ? String.valueOf(pageItems.get(pageItems.size() - 1).getTaskId())
                : null;

        return new CursorPageResponse<>(items, nextCursor);
    }

    // Get all tasks with offset pagination (kept for backward compatibility / internal use)
    @Transactional(readOnly = true)
    public Page<TaskResponse> getAllTasks(Pageable pageable) {

        return taskRepository.findAll(pageable)
                .map(this::mapToResponse);
    }

    // Get task by ID
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long taskId) {

        Task task = findTaskOrThrow(taskId);

        return mapToResponse(task);
    }

    // Update an existing task (owner only)
    @Transactional
    public TaskResponse updateTask(
            Long taskId,
            TaskRequest request
    ) {

        Task task = findTaskOrThrow(taskId);
        validateOwnership(task);

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setDueDate(request.getDueDate());

        User assignedTo = findUserOrThrow(request.getAssignedTo());
        User assignedBy = findUserOrThrow(request.getAssignedBy());

        validateAssignee(assignedTo);

        task.setAssignedTo(assignedTo);
        task.setAssignedBy(assignedBy);
        task.setPriority(request.getPriority());
        task.setStatus(request.getStatus());

        Task updatedTask = taskRepository.save(task);

        return mapToResponse(updatedTask);
    }

    // Delete task (owner only)
    @Transactional
    public void deleteTask(Long taskId) {

        Task task = findTaskOrThrow(taskId);
        validateOwnership(task);

        boolean deleted = taskRepository.deleteById(taskId);

        if (!deleted) {
            throw new ResourceNotFoundException(
                    "Task not found with id: " + taskId
            );
        }
    }

    // Get tasks by status
    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByStatus(
            TaskStatus status,
            Pageable pageable
    ) {

        return taskRepository.findByStatus(status, pageable)
                .map(this::mapToResponse);
    }

    // Get tasks by priority
    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByPriority(
            TaskPriority priority,
            Pageable pageable
    ) {

        return taskRepository.findByPriority(priority, pageable)
                .map(this::mapToResponse);
    }

    // Get tasks assigned to a particular user
    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByAssignedTo(
            Long userId,
            Pageable pageable
    ) {

        findUserOrThrow(userId);

        return taskRepository.findByAssignedTo(userId, pageable)
                .map(this::mapToResponse);
    }

    // Get tasks assigned by a particular user
    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByAssignedBy(
            Long userId,
            Pageable pageable
    ) {

        findUserOrThrow(userId);

        return taskRepository.findByAssignedBy(userId, pageable)
                .map(this::mapToResponse);
    }

    // Search tasks using optional filters
    @Transactional(readOnly = true)
    public Page<TaskResponse> searchTasks(
            TaskStatus status,
            TaskPriority priority,
            Long assignedTo,
            Pageable pageable
    ) {

        if (assignedTo != null) {
            findUserOrThrow(assignedTo);
        }

        return taskRepository.searchTasks(
                        status,
                        priority,
                        assignedTo,
                        pageable
                )
                .map(this::mapToResponse);
    }

    // Partially update a task (owner only)
    @Transactional
    public TaskResponse patchTask(
            Long taskId,
            TaskPatchRequest request
    ) {

        Task task = findTaskOrThrow(taskId);
        validateOwnership(task);

        if (request.getTitle() != null) {
            task.setTitle(request.getTitle());
        }

        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }

        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
        }

        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }

        if (request.getAssignedTo() != null) {

            User assignedTo =
                    findUserOrThrow(request.getAssignedTo());

            validateAssignee(assignedTo);

            task.setAssignedTo(assignedTo);
        }

        Task updatedTask = taskRepository.save(task);

        return mapToResponse(updatedTask);
    }

    private void validateOwnership(Task task) {
        Long currentUserId = getCurrentUserId();
        Long ownerId = task.getAssignedBy().getUserId();

        if (!ownerId.equals(currentUserId)) {
            throw new AccessDeniedException(
                    "You are not allowed to modify or delete another user's task"
            );
        }
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User is not authenticated");
        }

        Object principal = authentication.getPrincipal();
        String subject;
        if (principal instanceof Jwt jwt) {
            subject = jwt.getSubject();
        } else {
            subject = authentication.getName();
        }

        try {
            return Long.parseLong(subject);
        } catch (NumberFormatException ex) {
            throw new AccessDeniedException("Invalid user identifier in token");
        }
    }

    private Long parseCursor(String after) {
        if (after == null || after.isBlank()) {
            return null;
        }
        try {
            long cursor = Long.parseLong(after.trim());
            if (cursor < 0) {
                throw new IllegalArgumentException("Cursor must be a positive number");
            }
            return cursor;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid cursor value: " + after);
        }
    }

    // Reusable task lookup
    private Task findTaskOrThrow(Long taskId) {

        return taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Task not found with id: " + taskId
                ));
    }

    // Reusable user lookup
    private User findUserOrThrow(Long userId) {

        return userLookupRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + userId
                ));
    }

    // Validate task assignee
    private void validateAssignee(User assignedTo) {

        if (!assignedTo.isActive()) {
            throw new BusinessRuleException(
                    "Cannot assign a task to an inactive user"
            );
        }
    }

    // Convert Task entity to TaskResponse DTO
    private TaskResponse mapToResponse(Task task) {

        TaskResponse response = new TaskResponse();

        response.setTaskId(task.getTaskId());
        response.setTitle(task.getTitle());
        response.setDescription(task.getDescription());
        response.setCreatedAt(task.getCreatedAt());
        response.setUpdatedAt(task.getUpdatedAt());
        response.setDueDate(task.getDueDate());
        response.setAssignedTo(task.getAssignedTo().getUserId());
        response.setAssignedBy(task.getAssignedBy().getUserId());
        response.setPriority(task.getPriority());
        response.setStatus(task.getStatus());

        return response;
    }
}
