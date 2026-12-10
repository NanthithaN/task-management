
package com.example.task_management.exception;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {

        exceptionHandler = new GlobalExceptionHandler();

        request = mock(HttpServletRequest.class);

        when(request.getRequestURI()).thenReturn("/api/users/1");
    }

    @Test
    void handleNotFound_ShouldReturn404() {

        ResourceNotFoundException exception =
                new ResourceNotFoundException("User not found");

        var response = exceptionHandler.handleNotFound(exception, request);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("User not found", response.getBody().getMessage());
    }

    @Test
    void handleDuplicate_ShouldReturn409() {

        DuplicateResourceException exception =
                new DuplicateResourceException("Email already exists");

        var response = exceptionHandler.handleDuplicate(exception, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Email already exists", response.getBody().getMessage());
    }

    @Test
    void handleBusinessRule_ShouldReturn409() {

        BusinessRuleException exception =
                new BusinessRuleException(
                        "Only inactive users can be permanently deleted"
                );

        var response = exceptionHandler.handleBusinessRule(exception, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(
                "Only inactive users can be permanently deleted",
                response.getBody().getMessage()
        );
    }

    @Test
    void handleValidation_ShouldReturn400() {

        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "userRequest");

        bindingResult.addError(
                new FieldError(
                        "userRequest",
                        "email",
                        "Invalid email format"
                )
        );

        // A null MethodParameter is sufficient here because the handler
        // only reads the binding result.
        MethodArgumentNotValidException exception =
                mock(MethodArgumentNotValidException.class);

        when(exception.getBindingResult()).thenReturn(bindingResult);

        var response = exceptionHandler.handleValidation(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Invalid email format", response.getBody().getMessage());
    }

    @Test
    void handleInvalidRequestBody_ShouldReturn400() {

        HttpMessageNotReadableException exception =
                mock(HttpMessageNotReadableException.class);

        var response =
                exceptionHandler.handleInvalidRequestBody(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(
                "Invalid request body. Please check the JSON format and field values.",
                response.getBody().getMessage()
        );
    }

    @Test
    void handleTypeMismatch_ShouldReturn400() {

        MethodArgumentTypeMismatchException exception =
                mock(MethodArgumentTypeMismatchException.class);

        when(exception.getName()).thenReturn("id");

        var response =
                exceptionHandler.handleTypeMismatch(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(
                "Invalid value provided for parameter: id",
                response.getBody().getMessage()
        );
    }

    @Test
    void handleIllegalArgument_ShouldReturn400() {

        IllegalArgumentException exception =
                new IllegalArgumentException("Page number cannot be negative");

        var response =
                exceptionHandler.handleIllegalArgument(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(
                "Page number cannot be negative",
                response.getBody().getMessage()
        );
    }

    @Test
    void handleUnexpectedException_ShouldReturn500() {

        Exception exception =
                new RuntimeException("Database connection failed");

        var response =
                exceptionHandler.handleUnexpectedException(exception, request);

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "An unexpected error occurred. Please try again later.",
                response.getBody().getMessage()
        );

        // Internal exception details should not be exposed to the client.
        assertNotEquals(
                "Database connection failed",
                response.getBody().getMessage()
        );
    }
}
