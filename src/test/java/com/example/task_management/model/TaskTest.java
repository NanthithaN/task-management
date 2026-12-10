
package com.example.task_management.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TaskTest {

    @Test
    void parameterizedConstructor_ShouldInitializeFields() {

        LocalDateTime createdAt = LocalDateTime.now().minusDays(1);
        LocalDateTime updatedAt = LocalDateTime.now();
        LocalDate dueDate = LocalDate.now().plusDays(5);

        User assignedTo = new User();
        User assignedBy = new User();

        TaskPriority priority = TaskPriority.values()[0];
        TaskStatus status = TaskStatus.values()[0];

        Task task = new Task(
                1L,
                "Complete API",
                "Complete task management API",
                createdAt,
                updatedAt,
                dueDate,
                assignedTo,
                assignedBy,
                priority,
                status
        );

        assertEquals(1L, task.getTaskId());
        assertEquals("Complete API", task.getTitle());
        assertEquals("Complete task management API", task.getDescription());
        assertEquals(createdAt, task.getCreatedAt());
        assertEquals(updatedAt, task.getUpdatedAt());
        assertEquals(dueDate, task.getDueDate());
        assertSame(assignedTo, task.getAssignedTo());
        assertSame(assignedBy, task.getAssignedBy());
        assertEquals(priority, task.getPriority());
        assertEquals(status, task.getStatus());
    }

    @Test
    void onCreate_ShouldInitializeTimestamps() {

        Task task = new Task();

        assertNull(task.getCreatedAt());
        assertNull(task.getUpdatedAt());

        LocalDateTime before = LocalDateTime.now();

        task.onCreate();

        LocalDateTime after = LocalDateTime.now();

        assertNotNull(task.getCreatedAt());
        assertNotNull(task.getUpdatedAt());

        assertFalse(task.getCreatedAt().isBefore(before));
        assertFalse(task.getCreatedAt().isAfter(after));

        assertEquals(task.getCreatedAt(), task.getUpdatedAt());
    }

    @Test
    void onUpdate_ShouldUpdateUpdatedAt() throws InterruptedException {

        Task task = new Task();

        task.onCreate();

        LocalDateTime originalUpdatedAt = task.getUpdatedAt();

        // Ensure the next timestamp is distinguishable.
        Thread.sleep(2);

        task.onUpdate();

        assertNotNull(task.getUpdatedAt());
        assertTrue(task.getUpdatedAt().isAfter(originalUpdatedAt));
    }

    @Test
    void getVersion_ShouldReturnNullBeforePersistence() {

        Task task = new Task();

        assertNull(task.getVersion());
    }
}
