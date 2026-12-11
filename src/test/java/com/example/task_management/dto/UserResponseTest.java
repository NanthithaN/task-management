
package com.example.task_management.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class UserResponseTest {

    @Test
    void defaultConstructor_shouldCreateEmptyUserResponse() {
        UserResponse response = new UserResponse();

        assertNotNull(response);
        assertNull(response.getUserId());
        assertNull(response.getUserName());
        assertNull(response.getEmail());
        assertNull(response.getRegDate());
    }

    @Test
    void parameterizedConstructor_shouldInitializeAllFields() {
        LocalDateTime regDate = LocalDateTime.now();

        UserResponse response = new UserResponse(
                1L,
                "Nandita",
                "nandita@gmail.com",
                regDate
        );

        assertEquals(1L, response.getUserId());
        assertEquals("Nandita", response.getUserName());
        assertEquals("nandita@gmail.com", response.getEmail());
        assertEquals(regDate, response.getRegDate());
    }

    @Test
    void getters_shouldReturnCorrectValues() {
        LocalDateTime regDate = LocalDateTime.now();

        UserResponse response = new UserResponse(
                10L,
                "TestUser",
                "test@gmail.com",
                regDate
        );

        assertEquals(10L, response.getUserId());
        assertEquals("TestUser", response.getUserName());
        assertEquals("test@gmail.com", response.getEmail());
        assertEquals(regDate, response.getRegDate());
    }
}
