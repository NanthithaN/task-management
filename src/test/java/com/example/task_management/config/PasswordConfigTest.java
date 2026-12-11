
package com.example.task_management.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordConfigTest {

    private final PasswordConfig passwordConfig = new PasswordConfig();

    @Test
    void passwordEncoder_shouldReturnBCryptPasswordEncoder() {
        PasswordEncoder encoder = passwordConfig.passwordEncoder();

        assertNotNull(encoder);
        assertInstanceOf(BCryptPasswordEncoder.class, encoder);
    }

    @Test
    void passwordEncoder_shouldEncodePassword() {
        PasswordEncoder encoder = passwordConfig.passwordEncoder();

        String rawPassword = "Password@123";
        String encodedPassword = encoder.encode(rawPassword);

        assertNotNull(encodedPassword);
        assertNotEquals(rawPassword, encodedPassword);
    }

    @Test
    void passwordEncoder_shouldMatchOriginalPassword() {
        PasswordEncoder encoder = passwordConfig.passwordEncoder();

        String rawPassword = "Password@123";
        String encodedPassword = encoder.encode(rawPassword);

        assertTrue(encoder.matches(rawPassword, encodedPassword));
    }

    @Test
    void passwordEncoder_shouldRejectIncorrectPassword() {
        PasswordEncoder encoder = passwordConfig.passwordEncoder();

        String rawPassword = "Password@123";
        String encodedPassword = encoder.encode(rawPassword);

        assertFalse(encoder.matches("WrongPassword@123", encodedPassword));
    }

    @Test
    void passwordEncoder_shouldGenerateDifferentHashesForSamePassword() {
        PasswordEncoder encoder = passwordConfig.passwordEncoder();

        String rawPassword = "Password@123";

        String firstHash = encoder.encode(rawPassword);
        String secondHash = encoder.encode(rawPassword);

        assertNotEquals(firstHash, secondHash);

        assertTrue(encoder.matches(rawPassword, firstHash));
        assertTrue(encoder.matches(rawPassword, secondHash));
    }
}
