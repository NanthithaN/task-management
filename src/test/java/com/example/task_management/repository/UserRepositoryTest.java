
package com.example.task_management.repository;

import com.example.task_management.model.User;
import com.example.task_management.repository.jpa.JpaUserRepositoryAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles({"postgres", "test"})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import(JpaUserRepositoryAdapter.class)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User createUser(String name) {
        User user = new User();
        user.setUserName(name);
        user.setEmail(name.toLowerCase() + UUID.randomUUID() + "@test.com");
        user.setPassword("password12345");
        user.setActive(true);

        return userRepository.save(user);
    }

    @Test
    void saveUser_shouldGenerateIdAndRegistrationDate() {
        User user = createUser("saveuser");

        assertNotNull(user.getUserId());
        assertNotNull(user.getRegDate());
        assertTrue(user.isActive());
    }

    @Test
    void findByEmail_shouldReturnUserIgnoringCase() {
        User savedUser = createUser("emailuser");

        Optional<User> result =
                userRepository.findByEmail(savedUser.getEmail().toUpperCase());

        assertTrue(result.isPresent());
        assertEquals(savedUser.getUserId(), result.get().getUserId());
    }

    @Test
    void existsByEmail_shouldReturnTrueWhenEmailExists() {
        User savedUser = createUser("existsuser");

        boolean result =
                userRepository.existsByEmail(savedUser.getEmail());

        assertTrue(result);
    }

    @Test
    void findByActiveTrue_shouldReturnOnlyActiveUsers() {
        User activeUser = createUser("activeuser");

        User inactiveUser = createUser("inactiveuser");
        inactiveUser.setActive(false);
        userRepository.save(inactiveUser);

        List<User> result = userRepository.findByActiveTrue();

        assertFalse(result.isEmpty());
        assertTrue(result.stream().allMatch(User::isActive));
        assertTrue(result.stream()
                .anyMatch(user -> user.getUserId()
                        .equals(activeUser.getUserId())));
    }

    @Test
    void existsByUserIdAndActiveTrue_shouldReturnTrueForActiveUser() {
        User user = createUser("activecheck");

        boolean result =
                userRepository.existsByUserIdAndActiveTrue(user.getUserId());

        assertTrue(result);
    }

    @Test
    void existsByUserIdAndActiveFalse_shouldReturnTrueForInactiveUser() {
        User user = createUser("inactivecheck");
        user.setActive(false);
        userRepository.save(user);

        boolean result =
                userRepository.existsByUserIdAndActiveFalse(user.getUserId());

        assertTrue(result);
    }

    @Test
    void findById_shouldReturnUserWhenItExists() {
        User savedUser = createUser("finduser");

        Optional<User> result =
                userRepository.findById(savedUser.getUserId());

        assertTrue(result.isPresent());
        assertEquals(savedUser.getEmail(), result.get().getEmail());
    }

    @Test
    void findAll_shouldReturnSavedUsers() {
        User savedUser = createUser("alluser");

        List<User> result = userRepository.findAll();

        assertFalse(result.isEmpty());
        assertTrue(result.stream()
                .anyMatch(user -> user.getUserId()
                        .equals(savedUser.getUserId())));
    }

    @Test
    void deleteById_shouldDeleteUserWhenItExists() {
        User user = createUser("deleteuser");

        boolean result = userRepository.deleteById(user.getUserId());

        assertTrue(result);
        assertFalse(userRepository.findById(user.getUserId()).isPresent());
    }

    @Test
    void deleteById_shouldReturnFalseWhenUserDoesNotExist() {
        boolean result = userRepository.deleteById(-999L);

        assertFalse(result);
    }
}
