
package com.example.task_management.dto;

import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TaskResponseTest {

    @Test
    void defaultConstructor_shouldCreateEmptyTaskResponse() {
        TaskResponse response = new TaskResponse();

        assertNotNull(response);
        assertNull(response.getTaskId());
        assertNull(response.getTitle());
        assertNull(response.getDescription());
        assertNull(response.getCreatedAt());
        assertNull(response.getUpdatedAt());
        assertNull(response.getDueDate());
        assertNull(response.getAssignedTo());
        assertNull(response.getAssignedBy());
        assertNull(response.getPriority());
        assertNull(response.getStatus());
    }

    @Test
    void settersAndGetters_shouldWorkCorrectly() {
        TaskResponse response = new TaskResponse();

        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime updatedAt = createdAt.plusHours(1);
        LocalDate dueDate = LocalDate.now().plusDays(5);

        response.setTaskId(1L);
        response.setTitle("Complete project");
        response.setDescription("Complete the Spring Boot project");
        response.setCreatedAt(createdAt);
        response.setUpdatedAt(updatedAt);
        response.setDueDate(dueDate);
        response.setAssignedTo(2L);
        response.setAssignedBy(3L);
        response.setPriority(TaskPriority.HIGH);
        response.setStatus(TaskStatus.IN_PROGRESS);

        assertEquals(1L, response.getTaskId());
        assertEquals("Complete project", response.getTitle());
        assertEquals("Complete the Spring Boot project",
                response.getDescription());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals(updatedAt, response.getUpdatedAt());
        assertEquals(dueDate, response.getDueDate());
        assertEquals(2L, response.getAssignedTo());
        assertEquals(3L, response.getAssignedBy());
        assertEquals(TaskPriority.HIGH, response.getPriority());
        assertEquals(TaskStatus.IN_PROGRESS, response.getStatus());
    }
}
