
package com.example.task_management.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void defaultConstructor_shouldCreateEmptyUserRequest() {
        UserRequest request = new UserRequest();

        assertNotNull(request);
        assertNull(request.getUserName());
        assertNull(request.getEmail());
        assertNull(request.getPassword());
    }

    @Test
    void settersAndGetters_shouldWorkCorrectly() {
        UserRequest request = new UserRequest();

        request.setUserName("Nandita");
        request.setEmail("nandita@gmail.com");
        request.setPassword("Password@123");

        assertEquals("Nandita", request.getUserName());
        assertEquals("nandita@gmail.com", request.getEmail());
        assertEquals("Password@123", request.getPassword());
    }

    @Test
    void validation_shouldPassForValidUserRequest() {
        UserRequest request = createValidRequest();

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void validation_shouldFailWhenRequiredFieldsAreMissing() {
        UserRequest request = new UserRequest();

        assertEquals(3, validator.validate(request).size());
    }

    @Test
    void validation_shouldFailForShortUsername() {
        UserRequest request = createValidRequest();
        request.setUserName("AB");

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void validation_shouldFailForInvalidEmail() {
        UserRequest request = createValidRequest();
        request.setEmail("invalid-email");

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void validation_shouldFailForShortPassword() {
        UserRequest request = createValidRequest();
        request.setPassword("Ab@123");

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void validation_shouldFailWhenPasswordHasNoNumber() {
        UserRequest request = createValidRequest();
        request.setPassword("Password@ABC");

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void validation_shouldFailWhenPasswordHasNoSpecialCharacter() {
        UserRequest request = createValidRequest();
        request.setPassword("Password123");

        assertFalse(validator.validate(request).isEmpty());
    }

    private UserRequest createValidRequest() {
        UserRequest request = new UserRequest();

        request.setUserName("Nandita");
        request.setEmail("nandita@gmail.com");
        request.setPassword("Password@123");

        return request;
    }
}
