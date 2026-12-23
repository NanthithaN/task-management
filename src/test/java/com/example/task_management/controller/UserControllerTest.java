
package com.example.task_management.controller;

import com.example.task_management.dto.UserRequest;
import com.example.task_management.dto.UserResponse;
import com.example.task_management.service.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    private UserRequest userRequest;
    private UserResponse userResponse;

    @BeforeEach
    void setUp() {

        userRequest = new UserRequest();
        userRequest.setUserName("Nanthitha");
        userRequest.setEmail("nanthitha@gmail.com");
        userRequest.setPassword("StrongPass123!");

        userResponse = new UserResponse(
                1L,
                "Nanthitha",
                "nanthitha@gmail.com",
                LocalDateTime.now()
        );
    }

    // 1. CREATE USER - POST /api/users

    @Test
    void createUser_ShouldReturnCreated() throws Exception {

        when(userService.createUser(any(UserRequest.class)))
                .thenReturn(userResponse);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.userName").value("Nanthitha"))
                .andExpect(jsonPath("$.email").value("nanthitha@gmail.com"));

        verify(userService).createUser(any(UserRequest.class));
    }

    // 2. CREATE USER - INVALID REQUEST

    @Test
    void createUser_WithInvalidRequest_ShouldReturnBadRequest() throws Exception {

        UserRequest invalidRequest = new UserRequest();
        invalidRequest.setUserName("");
        invalidRequest.setEmail("invalid-email");
        invalidRequest.setPassword("123");

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).createUser(any(UserRequest.class));
    }

    // 3. GET ALL USERS - GET /api/users

    @Test
    void getAllUsers_ShouldReturnUserList() throws Exception {

        when(userService.getAllUsers())
                .thenReturn(List.of(userResponse));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(1))
                .andExpect(jsonPath("$[0].userName").value("Nanthitha"))
                .andExpect(jsonPath("$[0].email").value("nanthitha@gmail.com"));

        verify(userService).getAllUsers();
    }

    // 4. GET USER BY ID - GET /api/users/{id}

    @Test
    void getUserById_ShouldReturnUser() throws Exception {

        when(userService.getUserById(1L))
                .thenReturn(userResponse);

        mockMvc.perform(get("/api/users/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.userName").value("Nanthitha"))
                .andExpect(jsonPath("$.email").value("nanthitha@gmail.com"));

        verify(userService).getUserById(1L);
    }

    // 5. SEARCH USER BY EMAIL - GET /api/users/search

    @Test
    void getUserByEmail_ShouldReturnUser() throws Exception {

        when(userService.getUserByEmail("nanthitha@gmail.com"))
                .thenReturn(userResponse);

        mockMvc.perform(get("/api/users/search")
                        .param("email", "nanthitha@gmail.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.email").value("nanthitha@gmail.com"));

        verify(userService).getUserByEmail("nanthitha@gmail.com");
    }

    // 6. UPDATE USER - PUT /api/users/{id}

    @Test
    void updateUser_ShouldReturnUpdatedUser() throws Exception {

        when(userService.updateUser(eq(1L), any(UserRequest.class)))
                .thenReturn(userResponse);

        mockMvc.perform(put("/api/users/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.userName").value("Nanthitha"))
                .andExpect(jsonPath("$.email").value("nanthitha@gmail.com"));

        verify(userService).updateUser(eq(1L), any(UserRequest.class));
    }

    // 7. UPDATE USER - INVALID REQUEST

    @Test
    void updateUser_WithInvalidRequest_ShouldReturnBadRequest() throws Exception {

        UserRequest invalidRequest = new UserRequest();
        invalidRequest.setUserName("");
        invalidRequest.setEmail("invalid-email");
        invalidRequest.setPassword("123");

        mockMvc.perform(put("/api/users/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());

        verify(userService, never())
                .updateUser(eq(1L), any(UserRequest.class));
    }

    // 8. DELETE USER - DELETE /api/users/{id}

    @Test
    void deleteUser_ShouldReturnNoContent() throws Exception {

        doNothing().when(userService).deleteUser(1L);

        mockMvc.perform(delete("/api/users/{id}", 1L))
                .andExpect(status().isNoContent());

        verify(userService).deleteUser(1L);
    }
    @Test
    void permanentlyDeleteUser_ShouldReturnNoContent() throws Exception {

        doNothing().when(userService).permanentlyDeleteUser(1L);

        mockMvc.perform(delete("/api/users/{id}/permanent", 1L))
                .andExpect(status().isNoContent());

        verify(userService).permanentlyDeleteUser(1L);
    }
}
