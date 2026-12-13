
package com.example.task_management;

import com.example.task_management.dto.UserRequest;
import com.example.task_management.dto.UserResponse;
import com.example.task_management.dto.TaskRequest;
import com.example.task_management.dto.TaskResponse;
import com.example.task_management.dto.TaskPatchRequest;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "postgres"})
@Transactional
class TaskManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;


    // =====================================================
    // USER API INTEGRATION TESTS
    // =====================================================

    @Test
    void shouldCreateUser() throws Exception {

        UserRequest request = createUserRequest();

        String responseBody = mockMvc.perform(
                        post("/api/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").exists())
                .andExpect(jsonPath("$.userName").value(request.getUserName()))
                .andExpect(jsonPath("$.email").value(request.getEmail()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        UserResponse response = objectMapper.readValue(
                responseBody, UserResponse.class);

        assertNotNull(response.getUserId());
        assertEquals(request.getEmail(), response.getEmail());
    }


    @Test
    void shouldGetAllUsers() throws Exception {

        UserResponse user = createUser();

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[?(@.userId == " +
                        user.getUserId() + ")]").exists());
    }


    @Test
    void shouldGetUserById() throws Exception {

        UserResponse user = createUser();

        mockMvc.perform(get("/api/users/{id}", user.getUserId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(
                        user.getUserId()))
                .andExpect(jsonPath("$.email").value(
                        user.getEmail()));
    }


    @Test
    void shouldGetUserByEmail() throws Exception {

        UserResponse user = createUser();

        mockMvc.perform(get("/api/users/search")
                        .param("email", user.getEmail()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(
                        user.getUserId()))
                .andExpect(jsonPath("$.email").value(
                        user.getEmail()));
    }


    @Test
    void shouldUpdateUser() throws Exception {

        UserResponse user = createUser();

        UserRequest request = createUserRequest();
        request.setUserName("UpdatedUser");

        mockMvc.perform(put("/api/users/{id}", user.getUserId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userName").value("UpdatedUser"))
                .andExpect(jsonPath("$.email").value(request.getEmail()));

        mockMvc.perform(get("/api/users/{id}", user.getUserId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userName").value("UpdatedUser"));
    }


    @Test
    void shouldRejectDuplicateEmail() throws Exception {

        UserResponse firstUser = createUser();

        UserRequest duplicateRequest = createUserRequest();
        duplicateRequest.setEmail(firstUser.getEmail());

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                duplicateRequest)))
                .andExpect(status().isConflict());
    }


    @Test
    void shouldRejectUpdateWithDuplicateEmail() throws Exception {

        UserResponse firstUser = createUser();
        UserResponse secondUser = createUser();

        UserRequest request = createUserRequest();
        request.setEmail(firstUser.getEmail());

        mockMvc.perform(put("/api/users/{id}", secondUser.getUserId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }


    @Test
    void shouldRejectNonExistingUser() throws Exception {

        mockMvc.perform(get("/api/users/{id}", 999999999L))
                .andExpect(status().isNotFound());
    }


    @Test
    void shouldRejectInvalidUserRequest() throws Exception {

        UserRequest request = new UserRequest();

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }


    @Test
    void shouldSoftDeleteUser() throws Exception {

        UserResponse user = createUser();

        mockMvc.perform(delete("/api/users/{id}", user.getUserId()))
                .andExpect(status().isNoContent());

        // The user record should still exist after soft deletion.
        mockMvc.perform(get("/api/users/{id}", user.getUserId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(user.getUserId()));

        // An inactive user must not be assigned a new task.
        UserResponse creator = createUser();

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                user.getUserId()
        );

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }


    @Test
    void shouldRejectSoftDeletionWhenUserHasActiveTasks() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        createTask(creator.getUserId(), assignee.getUserId());

        mockMvc.perform(delete("/api/users/{id}", assignee.getUserId()))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/users/{id}", assignee.getUserId()))
                .andExpect(status().isOk());
    }


    @Test
    void shouldRejectPermanentDeletionWhenUserIsActive() throws Exception {

        UserResponse user = createUser();

        mockMvc.perform(delete("/api/users/{id}/permanent", user.getUserId()))
                .andExpect(status().isConflict());
    }


    @Test
    void shouldRejectPermanentDeletionWhenTaskHistoryExists() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                assignee.getUserId()
        );

        request.setStatus(TaskStatus.COMPLETED);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // Completed task allows soft deletion.
        mockMvc.perform(delete("/api/users/{id}", assignee.getUserId()))
                .andExpect(status().isNoContent());

        // But task history prevents permanent deletion.
        mockMvc.perform(delete(
                        "/api/users/{id}/permanent",
                        assignee.getUserId()))
                .andExpect(status().isConflict());
    }


    // =====================================================
    // TASK API INTEGRATION TESTS
    // =====================================================

    @Test
    void shouldCreateTask() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                assignee.getUserId()
        );

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.taskId").exists())
                .andExpect(jsonPath("$.title").value(request.getTitle()))
                .andExpect(jsonPath("$.assignedBy").value(
                        creator.getUserId()))
                .andExpect(jsonPath("$.assignedTo").value(
                        assignee.getUserId()));
    }


    @Test
    void shouldGetAllTasks() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskResponse task = createTask(
                creator.getUserId(),
                assignee.getUserId()
        );

        mockMvc.perform(get("/api/tasks")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "createdAt")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[?(@.taskId == " +
                        task.getTaskId() + ")]").exists());
    }


    @Test
    void shouldGetTaskById() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskResponse task = createTask(
                creator.getUserId(),
                assignee.getUserId()
        );

        mockMvc.perform(get("/api/tasks/{id}", task.getTaskId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(task.getTaskId()))
                .andExpect(jsonPath("$.title").value(task.getTitle()));
    }


    @Test
    void shouldUpdateTask() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskResponse task = createTask(
                creator.getUserId(),
                assignee.getUserId()
        );

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                assignee.getUserId()
        );

        request.setTitle("Updated Integration Task");
        request.setStatus(TaskStatus.COMPLETED);

        mockMvc.perform(put("/api/tasks/{id}", task.getTaskId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(
                        "Updated Integration Task"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }


    @Test
    void shouldPatchTaskFields() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskResponse task = createTask(
                creator.getUserId(),
                assignee.getUserId()
        );

        TaskPatchRequest request = new TaskPatchRequest();
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setTitle("Patched Task");

        mockMvc.perform(patch("/api/tasks/{id}", task.getTaskId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.title").value("Patched Task"));
    }


    @Test
    void shouldRejectPatchWithNonExistingAssignee() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskResponse task = createTask(
                creator.getUserId(),
                assignee.getUserId()
        );

        TaskPatchRequest request = new TaskPatchRequest();
        request.setAssignedTo(Long.MAX_VALUE);

        mockMvc.perform(patch("/api/tasks/{id}", task.getTaskId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }


    @Test
    void shouldRejectTaskWithNonExistingAssignee() throws Exception {

        UserResponse creator = createUser();

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                Long.MAX_VALUE
        );

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }


    @Test
    void shouldRejectTaskAssignmentToInactiveUser() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        mockMvc.perform(delete("/api/users/{id}", assignee.getUserId()))
                .andExpect(status().isNoContent());

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                assignee.getUserId()
        );

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }


    @Test
    void shouldDeleteTask() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskResponse task = createTask(
                creator.getUserId(),
                assignee.getUserId()
        );

        mockMvc.perform(delete("/api/tasks/{id}", task.getTaskId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/tasks/{id}", task.getTaskId()))
                .andExpect(status().isNotFound());
    }


    @Test
    void shouldRejectDeletingNonExistingTask() throws Exception {

        mockMvc.perform(delete("/api/tasks/{id}", 999999999L))
                .andExpect(status().isNotFound());
    }


    // =====================================================
    // TASK FILTERING AND SEARCH API TESTS
    // =====================================================

    @Test
    void shouldSearchTasksByStatus() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskResponse task = createTask(
                creator.getUserId(),
                assignee.getUserId()
        );

        mockMvc.perform(get("/api/tasks/status/NOT_STARTED")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.taskId == " +
                        task.getTaskId() + ")]").exists());
    }


    @Test
    void shouldSearchTasksByPriority() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                assignee.getUserId()
        );

        request.setPriority(TaskPriority.HIGH);

        TaskResponse task = createTask(request);

        mockMvc.perform(get("/api/tasks/priority/HIGH")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.taskId == " +
                        task.getTaskId() + ")]").exists());
    }


    @Test
    void shouldSearchTasksByAssignedTo() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskResponse task = createTask(
                creator.getUserId(),
                assignee.getUserId()
        );

        mockMvc.perform(get(
                        "/api/tasks/assigned-to/{userId}",
                        assignee.getUserId())
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.taskId == " +
                        task.getTaskId() + ")]").exists());
    }


    @Test
    void shouldSearchTasksByAssignedBy() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskResponse task = createTask(
                creator.getUserId(),
                assignee.getUserId()
        );

        mockMvc.perform(get(
                        "/api/tasks/assigned-by/{userId}",
                        creator.getUserId())
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.taskId == " +
                        task.getTaskId() + ")]").exists());
    }


    @Test
    void shouldRejectAssignedBySearchForNonExistingUser() throws Exception {

        mockMvc.perform(get("/api/tasks/assigned-by/{userId}", 999999999L))
                .andExpect(status().isNotFound());
    }


    @Test
    void shouldSearchTasksUsingMultipleFilters() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        TaskRequest request = createTaskRequest(
                creator.getUserId(),
                assignee.getUserId()
        );

        request.setPriority(TaskPriority.HIGH);

        TaskResponse task = createTask(request);

        mockMvc.perform(get("/api/tasks/search")
                        .param("status", "NOT_STARTED")
                        .param("priority", "HIGH")
                        .param("assignedTo", assignee.getUserId().toString())
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.taskId == " +
                        task.getTaskId() + ")]").exists());
    }


    @Test
    void shouldSearchTasksWithoutOptionalFilters() throws Exception {

        mockMvc.perform(get("/api/tasks/search")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }


    @Test
    void shouldRejectSearchForNonExistingAssignee() throws Exception {

        mockMvc.perform(get("/api/tasks/search")
                        .param("assignedTo", "999999999"))
                .andExpect(status().isNotFound());
    }


    // =====================================================
    // PAGINATION AND SORTING VALIDATION TESTS
    // =====================================================

    @Test
    void shouldRejectNegativePageNumber() throws Exception {

        mockMvc.perform(get("/api/tasks")
                        .param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Page number cannot be negative"));
    }


    @Test
    void shouldRejectInvalidPageSize() throws Exception {

        mockMvc.perform(get("/api/tasks")
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Page size must be between 1 and 100"));
    }


    @Test
    void shouldRejectZeroPageSize() throws Exception {

        mockMvc.perform(get("/api/tasks")
                        .param("size", "0"))
                .andExpect(status().isBadRequest());
    }


    @Test
    void shouldRejectInvalidSortField() throws Exception {

        mockMvc.perform(get("/api/tasks")
                        .param("sortBy", "password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid sort field: password"));
    }


    @Test
    void shouldRejectInvalidSortDirection() throws Exception {

        mockMvc.perform(get("/api/tasks")
                        .param("direction", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Direction must be either ASC or DESC"));
    }


    @Test
    void shouldRejectInvalidTaskStatus() throws Exception {

        mockMvc.perform(get("/api/tasks/status/INVALID"))
                .andExpect(status().isBadRequest());
    }


    @Test
    void shouldRejectInvalidTaskPriority() throws Exception {

        mockMvc.perform(get("/api/tasks/priority/INVALID"))
                .andExpect(status().isBadRequest());
    }


    @Test
    void shouldRejectInvalidPathVariableType() throws Exception {

        mockMvc.perform(get("/api/tasks/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid value provided for parameter: id"));
    }


    @Test
    void shouldAcceptValidPaginationAndSorting() throws Exception {

        mockMvc.perform(get("/api/tasks")
                        .param("page", "0")
                        .param("size", "5")
                        .param("sortBy", "title")
                        .param("direction", "asc"))
                .andExpect(status().isOk());
    }


    // =====================================================
    // REQUEST BODY ERROR HANDLING TESTS
    // =====================================================

    @Test
    void shouldRejectMalformedJson() throws Exception {

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ invalid json }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid request body. Please check the JSON format and field values."));
    }


    @Test
    void shouldRejectInvalidEnumInRequestBody() throws Exception {

        UserResponse creator = createUser();
        UserResponse assignee = createUser();

        String invalidJson = """
                {
                    "title": "Test task",
                    "description": "Testing invalid enum",
                    "dueDate": "%s",
                    "assignedTo": %d,
                    "assignedBy": %d,
                    "priority": "INVALID",
                    "status": "NOT_STARTED"
                }
                """.formatted(
                LocalDate.now().plusDays(7),
                assignee.getUserId(),
                creator.getUserId()
        );

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid request body. Please check the JSON format and field values."));
    }


    // =====================================================
    // REUSABLE TEST DATA METHODS
    // =====================================================

    private UserRequest createUserRequest() {

        UserRequest request = new UserRequest();

        String uniqueId = UUID.randomUUID().toString();

        request.setUserName("TestUser");
        request.setEmail("test_" + uniqueId + "@example.com");
        request.setPassword("Password@123");

        return request;
    }


    private UserResponse createUser() throws Exception {

        UserRequest request = createUserRequest();

        String response = mockMvc.perform(
                        post("/api/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readValue(response, UserResponse.class);
    }


    private TaskRequest createTaskRequest(
            Long assignedBy,
            Long assignedTo) {

        TaskRequest request = new TaskRequest();

        request.setTitle("Integration Test Task");
        request.setDescription(
                "Testing API, service, repository and database integration"
        );
        request.setDueDate(LocalDate.now().plusDays(7));
        request.setAssignedTo(assignedTo);
        request.setAssignedBy(assignedBy);
        request.setPriority(TaskPriority.MEDIUM);
        request.setStatus(TaskStatus.NOT_STARTED);

        return request;
    }


    private TaskResponse createTask(
            Long assignedBy,
            Long assignedTo) throws Exception {

        return createTask(createTaskRequest(assignedBy, assignedTo));
    }


    private TaskResponse createTask(TaskRequest request) throws Exception {

        String response = mockMvc.perform(
                        post("/api/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readValue(response, TaskResponse.class);
    }
}
