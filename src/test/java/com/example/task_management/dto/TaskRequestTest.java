
package com.example.task_management.dto;

import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TaskRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void defaultConstructor_shouldCreateEmptyTaskRequest() {
        TaskRequest request = new TaskRequest();

        assertNotNull(request);
        assertNull(request.getTitle());
        assertNull(request.getDescription());
        assertNull(request.getDueDate());
        assertNull(request.getAssignedTo());
        assertNull(request.getAssignedBy());
        assertNull(request.getPriority());
        assertNull(request.getStatus());
    }

    @Test
    void settersAndGetters_shouldWorkCorrectly() {
        TaskRequest request = new TaskRequest();

        request.setTitle("Complete project");
        request.setDescription("Complete the Spring Boot project");
        request.setDueDate(LocalDate.now().plusDays(5));
        request.setAssignedTo(1L);
        request.setAssignedBy(2L);
        request.setPriority(TaskPriority.HIGH);
        request.setStatus(TaskStatus.IN_PROGRESS);

        assertEquals("Complete project", request.getTitle());
        assertEquals("Complete the Spring Boot project",
                request.getDescription());
        assertEquals(LocalDate.now().plusDays(5), request.getDueDate());
        assertEquals(1L, request.getAssignedTo());
        assertEquals(2L, request.getAssignedBy());
        assertEquals(TaskPriority.HIGH, request.getPriority());
        assertEquals(TaskStatus.IN_PROGRESS, request.getStatus());
    }

    @Test
    void validation_shouldPassForValidTaskRequest() {
        TaskRequest request = new TaskRequest();

        request.setTitle("Complete project");
        request.setDescription("Complete the Spring Boot project");
        request.setDueDate(LocalDate.now().plusDays(5));
        request.setAssignedTo(1L);
        request.setAssignedBy(2L);
        request.setPriority(TaskPriority.HIGH);
        request.setStatus(TaskStatus.IN_PROGRESS);

        Set<?> violations = validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    @Test
    void validation_shouldFailWhenRequiredFieldsAreMissing() {
        TaskRequest request = new TaskRequest();

        Set<?> violations = validator.validate(request);

        assertEquals(7, violations.size());
    }

    @Test
    void validation_shouldFailForInvalidTitle() {
        TaskRequest request = createValidRequest();
        request.setTitle("AB");

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void validation_shouldFailForPastDueDate() {
        TaskRequest request = createValidRequest();
        request.setDueDate(LocalDate.now().minusDays(1));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void validation_shouldFailForNonPositiveAssignedTo() {
        TaskRequest request = createValidRequest();
        request.setAssignedTo(0L);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void validation_shouldFailForNonPositiveAssignedBy() {
        TaskRequest request = createValidRequest();
        request.setAssignedBy(-1L);

        assertFalse(validator.validate(request).isEmpty());
    }

    private TaskRequest createValidRequest() {
        TaskRequest request = new TaskRequest();

        request.setTitle("Complete project");
        request.setDescription("Complete the Spring Boot project");
        request.setDueDate(LocalDate.now().plusDays(5));
        request.setAssignedTo(1L);
        request.setAssignedBy(2L);
        request.setPriority(TaskPriority.HIGH);
        request.setStatus(TaskStatus.IN_PROGRESS);

        return request;
    }
}
