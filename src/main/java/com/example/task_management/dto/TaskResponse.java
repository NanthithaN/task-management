package com.example.task_management.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;

public class TaskResponse {

    private Long taskId;
    private String title;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDate dueDate;
    private Long assignedTo;
    private Long assignedBy;
    private TaskPriority priority;
    private TaskStatus status;

    public TaskResponse() {
    }

    public Long getTaskId() {
        return taskId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Long getAssignedTo() {
        return assignedTo;
    }

    public Long getAssignedBy(){ return assignedBy; }

    public TaskPriority getPriority() {
        return priority;
    }

    public TaskStatus getStatus() {
        return status;
    }
}