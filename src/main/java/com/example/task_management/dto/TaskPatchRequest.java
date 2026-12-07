package com.example.task_management.dto;

import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import jakarta.validation.constraints.Positive;

public class TaskPatchRequest {

    private String title;
    private String description;
    private TaskStatus status;
    private TaskPriority priority;

    @Positive(message = "Assigned user ID must be positive")
    private Long assignedTo;

    @Positive(message = "Assigned by user ID must be positive")
    private Long assignedBy;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public void setPriority(TaskPriority priority) {
        this.priority = priority;
    }

    public Long getAssignedTo() {
        return assignedTo;
    }

    public void setAssignedTo(Long assignedTo) {
        this.assignedTo = assignedTo;
    }

    public Long getAssignedBy() {
        return assignedBy;
    }

    public void setAssignedBy(Long assignedBy) {
        this.assignedBy = assignedBy;
    }
}