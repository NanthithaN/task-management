
package com.example.task_management.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void onCreate_ShouldInitializeRegistrationDate() {

        User user = new User();

        assertNull(user.getRegDate());

        LocalDateTime before = LocalDateTime.now();

        user.onCreate();

        LocalDateTime after = LocalDateTime.now();

        assertNotNull(user.getRegDate());
        assertFalse(user.getRegDate().isBefore(before));
        assertFalse(user.getRegDate().isAfter(after));
    }

    @Test
    void setUserId_ShouldSetUserId() {

        User user = new User();

        user.setUserId(10L);

        assertEquals(10L, user.getUserId());
    }
}
