package com.example.task_management.service;

import com.example.task_management.dto.TaskRequest;
import com.example.task_management.dto.TaskResponse;

import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;

import com.example.task_management.repository.TaskRepository;
import com.example.task_management.repository.UserRepository;
import org.springframework.transaction.annotation.Transactional;
import com.example.task_management.model.User;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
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

    public TaskResponse createTask(TaskRequest request) {

        validateUsers(request.getAssignedTo(), request.getAssignedBy());

        Task task = new Task();

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setDueDate(request.getDueDate());

        task.setAssignedTo(request.getAssignedTo());
        task.setAssignedBy(request.getAssignedBy());

        task.setPriority(request.getPriority());
        task.setStatus(request.getStatus());

        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());

        Task savedTask = taskRepository.save(task);

        return mapToResponse(savedTask);
    }

    @Transactional
    public List<TaskResponse> getAllTasks() {

        return taskRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public TaskResponse getTaskById(Long taskId) {

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Task not found"));

        return mapToResponse(task);
    }

    @Transactional
    public TaskResponse updateTask(Long taskId, TaskRequest request) {

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Task not found"));

        validateUsers(request.getAssignedTo(), request.getAssignedBy());

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setDueDate(request.getDueDate());

        task.setAssignedTo(request.getAssignedTo());
        task.setAssignedBy(request.getAssignedBy());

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
            throw new IllegalArgumentException("Task not found");
        }
    }

    @Transactional
    public List<TaskResponse> getTasksByStatus(TaskStatus status) {

        return taskRepository.findByStatus(status)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public List<TaskResponse> getTasksByPriority(TaskPriority priority) {

        return taskRepository.findByPriority(priority)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public List<TaskResponse> getTasksByAssignedTo(Long userId) {

        checkUserExists(userId);

        return taskRepository.findByAssignedTo(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public List<TaskResponse> getTasksByAssignedBy(Long userId) {

        checkUserExists(userId);

        return taskRepository.findByAssignedBy(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Search tasks using multiple filters
    @Transactional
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
                                task.getAssignedTo().equals(assignedTo))
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    private void validateUsers(Long assignedTo, Long assignedBy) {

        checkUserExists(assignedTo);
        checkUserExists(assignedBy);
    }

    @Transactional
    private void checkUserExists(Long userId) {

        userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found with ID: " + userId));
    }

    private TaskResponse mapToResponse(Task task) {

        TaskResponse response = new TaskResponse();

        response.setTaskId(task.getTaskId());
        response.setTitle(task.getTitle());
        response.setDescription(task.getDescription());

        response.setCreatedAt(task.getCreatedAt());
        response.setUpdatedAt(task.getUpdatedAt());
        response.setDueDate(task.getDueDate());

        response.setAssignedTo(task.getAssignedTo());
        response.setAssignedBy(task.getAssignedBy());

        response.setPriority(task.getPriority());
        response.setStatus(task.getStatus());

        return response;
    }
}
