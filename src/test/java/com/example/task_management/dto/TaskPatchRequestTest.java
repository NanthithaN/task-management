
package com.example.task_management.dto;

import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TaskPatchRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void defaultConstructor_shouldCreateEmptyTaskPatchRequest() {
        TaskPatchRequest request = new TaskPatchRequest();

        assertNotNull(request);
        assertNull(request.getTitle());
        assertNull(request.getDescription());
        assertNull(request.getStatus());
        assertNull(request.getPriority());
        assertNull(request.getAssignedTo());
        assertNull(request.getAssignedBy());
    }

    @Test
    void settersAndGetters_shouldWorkCorrectly() {
        TaskPatchRequest request = new TaskPatchRequest();

        request.setTitle("Updated task");
        request.setDescription("Updated description");
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setPriority(TaskPriority.HIGH);
        request.setAssignedTo(1L);
        request.setAssignedBy(2L);

        assertEquals("Updated task", request.getTitle());
        assertEquals("Updated description", request.getDescription());
        assertEquals(TaskStatus.IN_PROGRESS, request.getStatus());
        assertEquals(TaskPriority.HIGH, request.getPriority());
        assertEquals(1L, request.getAssignedTo());
        assertEquals(2L, request.getAssignedBy());
    }

    @Test
    void validation_shouldPassForPositiveAssignedUserIds() {
        TaskPatchRequest request = new TaskPatchRequest();

        request.setAssignedTo(1L);
        request.setAssignedBy(2L);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void validation_shouldFailForZeroAssignedTo() {
        TaskPatchRequest request = new TaskPatchRequest();

        request.setAssignedTo(0L);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void validation_shouldFailForNegativeAssignedBy() {
        TaskPatchRequest request = new TaskPatchRequest();

        request.setAssignedBy(-1L);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void validation_shouldPassWhenOptionalFieldsAreNull() {
        TaskPatchRequest request = new TaskPatchRequest();

        assertTrue(validator.validate(request).isEmpty());
    }
}
