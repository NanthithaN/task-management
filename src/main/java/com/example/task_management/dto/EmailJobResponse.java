package com.example.task_management.dto;

import com.example.task_management.model.EmailJob;
import com.example.task_management.model.EmailJobStatus;

import java.time.LocalDateTime;

public class EmailJobResponse {

    private Long id;
    private Long taskId;
    private String recipientEmail;
    private String subject;
    private String body;
    private EmailJobStatus status;
    private int attempts;
    private LocalDateTime nextAttemptAt;
    private String lastError;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public EmailJobResponse() {
    }

    public static EmailJobResponse from(EmailJob job) {
        EmailJobResponse response = new EmailJobResponse();
        response.id = job.getId();
        response.taskId = job.getTaskId();
        response.recipientEmail = job.getRecipientEmail();
        response.subject = job.getSubject();
        response.body = job.getBody();
        response.status = job.getStatus();
        response.attempts = job.getAttempts();
        response.nextAttemptAt = job.getNextAttemptAt();
        response.lastError = job.getLastError();
        response.createdAt = job.getCreatedAt();
        response.updatedAt = job.getUpdatedAt();
        return response;
    }

    public Long getId() {
        return id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public EmailJobStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public LocalDateTime getNextAttemptAt() {
        return nextAttemptAt;
    }

    public String getLastError() {
        return lastError;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
