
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

        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());

        Task savedTask = taskRepository.save(task);

        return mapToResponse(savedTask);
    }

    public List<TaskResponse> getAllTasks() {

        return taskRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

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

        task.setUpdatedAt(LocalDateTime.now());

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
    public List<TaskResponse> getTasksByStatus(TaskStatus status) {

        return taskRepository.findByStatus(status)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<TaskResponse> getTasksByPriority(TaskPriority priority) {

        return taskRepository.findByPriority(priority)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<TaskResponse> getTasksByAssignedTo(Long userId) {

        findUserOrThrow(userId);

        return taskRepository.findByAssignedTo(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<TaskResponse> getTasksByAssignedBy(Long userId) {

        findUserOrThrow(userId);

        return taskRepository.findByAssignedBy(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<TaskResponse> searchTasks(
            TaskStatus status,
            TaskPriority priority,
            Long assignedTo) {

        return taskRepository.findAll()
                .stream()
                .filter(task ->
                        status == null || task.getStatus() == status)
                .filter(task ->
                        priority == null || task.getPriority() == priority)
                .filter(task ->
                        assignedTo == null ||
                                task.getAssignedTo().getUserId().equals(assignedTo))
                .map(this::mapToResponse)
                .toList();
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
        task.setUpdatedAt(LocalDateTime.now());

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
