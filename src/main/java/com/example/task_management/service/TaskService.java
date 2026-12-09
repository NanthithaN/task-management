
package com.example.task_management.service;

import com.example.task_management.dto.TaskRequest;
import com.example.task_management.dto.TaskResponse;

import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.model.User;

import com.example.task_management.repository.TaskRepository;
import com.example.task_management.repository.UserRepository;
import com.example.task_management.exception.BusinessRuleException;
import com.example.task_management.exception.ResourceNotFoundException;
import com.example.task_management.dto.TaskPatchRequest;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public TaskService(
            TaskRepository taskRepository,
            UserRepository userRepository) {

        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public TaskResponse createTask(TaskRequest request) {

        Task task = new Task();

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setDueDate(request.getDueDate());

        User assignedTo = findUserOrThrow(request.getAssignedTo());
        User assignedBy = findUserOrThrow(request.getAssignedBy());

        if (!assignedTo.isActive()) {
            throw new BusinessRuleException(
                    "Cannot assign a task to an inactive user"
            );
        }

        task.setAssignedTo(assignedTo);
        task.setAssignedBy(assignedBy);

        task.setPriority(request.getPriority());
        task.setStatus(request.getStatus());

        Task savedTask = taskRepository.save(task);

        return mapToResponse(savedTask);
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> getAllTasks(Pageable pageable) {
        return taskRepository.findAll(pageable)
                .map(this::mapToResponse);
    }
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long taskId) {

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Task not found with id: " + taskId
                ));

        return mapToResponse(task);
    }

    @Transactional
    public TaskResponse updateTask(Long taskId, TaskRequest request) {

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Task not found with id: " + taskId
                ));

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setDueDate(request.getDueDate());

        User assignedTo = findUserOrThrow(request.getAssignedTo());
        User assignedBy = findUserOrThrow(request.getAssignedBy());

        if (!assignedTo.isActive()) {
            throw new BusinessRuleException(
                    "Cannot assign a task to an inactive user"
            );
        }

        task.setAssignedTo(assignedTo);
        task.setAssignedBy(assignedBy);

        task.setPriority(request.getPriority());
        task.setStatus(request.getStatus());

        Task updatedTask = taskRepository.save(task);

        return mapToResponse(updatedTask);
    }

    @Transactional
    public void deleteTask(Long taskId) {

        boolean deleted = taskRepository.deleteById(taskId);

        if (!deleted) {
            throw new ResourceNotFoundException(
                    "Task not found with id: " + taskId
            );
        }
    }
    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByStatus(
            TaskStatus status, Pageable pageable) {

        return taskRepository.findByStatus(status, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByPriority(
            TaskPriority priority, Pageable pageable) {

        return taskRepository.findByPriority(priority, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByAssignedTo(
            Long userId, Pageable pageable) {

        findUserOrThrow(userId);

        return taskRepository.findByAssignedTo(userId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByAssignedBy(
            Long userId, Pageable pageable) {

        findUserOrThrow(userId);

        return taskRepository.findByAssignedBy(userId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> searchTasks(
            TaskStatus status,
            TaskPriority priority,
            Long assignedTo,
            Pageable pageable) {

        if (assignedTo != null) {
            findUserOrThrow(assignedTo);
        }

        return taskRepository.searchTasks(
                        status, priority, assignedTo, pageable)
                .map(this::mapToResponse);
    }

    private User findUserOrThrow(Long userId) {

        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + userId
                ));
    }
    @Transactional
    public TaskResponse patchTask(
            Long taskId,
            TaskPatchRequest request) {

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Task not found"));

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

            User assignedTo = findUserOrThrow(request.getAssignedTo());

            if (!assignedTo.isActive()) {
                throw new BusinessRuleException(
                        "Cannot assign a task to an inactive user"
                );
            }

            task.setAssignedTo(assignedTo);
        }

        Task updatedTask = taskRepository.save(task);

        return mapToResponse(updatedTask);
    }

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
