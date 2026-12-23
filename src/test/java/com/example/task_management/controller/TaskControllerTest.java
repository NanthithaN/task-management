package com.example.task_management.controller;

import com.example.task_management.dto.CursorPageResponse;
import com.example.task_management.dto.TaskPatchRequest;
import com.example.task_management.dto.TaskRequest;
import com.example.task_management.dto.TaskResponse;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.service.IdempotentTaskCreationService;
import com.example.task_management.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private IdempotentTaskCreationService idempotentTaskCreationService;

    private TaskResponse taskResponse;
    private TaskRequest taskRequest;
    private TaskStatus status;
    private TaskPriority priority;

    @BeforeEach
    void setUp() {
        taskResponse = new TaskResponse();
        taskResponse.setTaskId(1L);
        taskResponse.setTitle("Complete project");
        taskResponse.setDescription("Complete Spring Boot project");
        taskResponse.setCreatedAt(LocalDateTime.now());
        taskResponse.setUpdatedAt(LocalDateTime.now());
        taskResponse.setDueDate(LocalDate.now().plusDays(10));
        taskResponse.setAssignedTo(2L);
        taskResponse.setAssignedBy(1L);

        status = TaskStatus.values()[0];
        priority = TaskPriority.values()[0];

        taskResponse.setStatus(status);
        taskResponse.setPriority(priority);

        taskRequest = new TaskRequest();
        taskRequest.setTitle("Complete project");
        taskRequest.setDescription("Complete Spring Boot project");
        taskRequest.setDueDate(LocalDate.now().plusDays(10));
        taskRequest.setAssignedTo(2L);
        taskRequest.setAssignedBy(1L);
        taskRequest.setPriority(priority);
        taskRequest.setStatus(status);
    }

    private Page<TaskResponse> createTaskPage() {
        return new PageImpl<>(
                List.of(taskResponse),
                PageRequest.of(0, 10),
                1
        );
    }

    @Test
    void createTask_ShouldReturnCreated() throws Exception {
        String key = UUID.randomUUID().toString();
        when(idempotentTaskCreationService.createTask(eq(key), any(TaskRequest.class)))
                .thenReturn(taskResponse);

        mockMvc.perform(post("/api/tasks")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.taskId").value(1))
                .andExpect(jsonPath("$.title").value("Complete project"));

        verify(idempotentTaskCreationService).createTask(eq(key), any(TaskRequest.class));
    }

    @Test
    void createTask_WithoutIdempotencyKey_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Required header is missing: Idempotency-Key"));

        verifyNoInteractions(idempotentTaskCreationService);
    }

    @Test
    void createTask_WithInvalidRequest_ShouldReturnBadRequest() throws Exception {
        TaskRequest invalidRequest = new TaskRequest();
        invalidRequest.setTitle("");
        invalidRequest.setDescription("");
        invalidRequest.setDueDate(LocalDate.now().minusDays(1));
        invalidRequest.setAssignedTo(-1L);
        invalidRequest.setAssignedBy(-1L);

        mockMvc.perform(post("/api/tasks")
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(idempotentTaskCreationService);
    }

    @Test
    void getAllTasks_ShouldReturnCursorPage() throws Exception {
        CursorPageResponse<TaskResponse> cursorPage = new CursorPageResponse<>(List.of(taskResponse), "1");
        when(taskService.getTasksWithCursor(eq(null), eq(null), eq(20)))
                .thenReturn(cursorPage);

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].taskId").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Complete project"))
                .andExpect(jsonPath("$.nextCursor").value("1"));

        verify(taskService).getTasksWithCursor(null, null, 20);
    }

    @Test
    void getAllTasks_WithStatusLimitAndAfter_ShouldDelegateToService() throws Exception {
        CursorPageResponse<TaskResponse> cursorPage = new CursorPageResponse<>(List.of(taskResponse), null);
        when(taskService.getTasksWithCursor(eq(TaskStatus.NOT_STARTED), eq("10"), eq(150)))
                .thenReturn(cursorPage);

        mockMvc.perform(get("/api/tasks")
                        .param("status", "NOT_STARTED")
                        .param("limit", "150")
                        .param("after", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].taskId").value(1))
                .andExpect(jsonPath("$.nextCursor").doesNotExist());

        verify(taskService).getTasksWithCursor(TaskStatus.NOT_STARTED, "10", 150);
    }

    @Test
    void getTaskById_ShouldReturnTask() throws Exception {
        when(taskService.getTaskById(1L)).thenReturn(taskResponse);

        mockMvc.perform(get("/api/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(1))
                .andExpect(jsonPath("$.title").value("Complete project"));

        verify(taskService).getTaskById(1L);
    }

    @Test
    void updateTask_ShouldReturnUpdatedTask() throws Exception {
        when(taskService.updateTask(eq(1L), any(TaskRequest.class)))
                .thenReturn(taskResponse);

        mockMvc.perform(put("/api/tasks/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(1));

        verify(taskService).updateTask(eq(1L), any(TaskRequest.class));
    }

    @Test
    void patchTask_ShouldReturnUpdatedTask() throws Exception {
        TaskPatchRequest patchRequest = new TaskPatchRequest();
        patchRequest.setTitle("Updated task title");

        when(taskService.patchTask(eq(1L), any(TaskPatchRequest.class)))
                .thenReturn(taskResponse);

        mockMvc.perform(patch("/api/tasks/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(1));

        verify(taskService).patchTask(eq(1L), any(TaskPatchRequest.class));
    }

    @Test
    void patchTask_WithInvalidAssignedUser_ShouldReturnBadRequest() throws Exception {
        TaskPatchRequest patchRequest = new TaskPatchRequest();
        patchRequest.setAssignedTo(-1L);

        mockMvc.perform(patch("/api/tasks/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchRequest)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void deleteTask_ShouldReturnNoContent() throws Exception {
        doNothing().when(taskService).deleteTask(1L);

        mockMvc.perform(delete("/api/tasks/1"))
                .andExpect(status().isNoContent());

        verify(taskService).deleteTask(1L);
    }

    @Test
    void getTasksByStatus_ShouldReturnTasks() throws Exception {
        when(taskService.getTasksByStatus(eq(status), any(Pageable.class)))
                .thenReturn(createTaskPage());

        mockMvc.perform(get("/api/tasks/status/" + status.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].taskId").value(1));

        verify(taskService).getTasksByStatus(eq(status), any(Pageable.class));
    }

    @Test
    void getTasksByPriority_ShouldReturnTasks() throws Exception {
        when(taskService.getTasksByPriority(eq(priority), any(Pageable.class)))
                .thenReturn(createTaskPage());

        mockMvc.perform(get("/api/tasks/priority/" + priority.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].taskId").value(1));

        verify(taskService).getTasksByPriority(eq(priority), any(Pageable.class));
    }

    @Test
    void getTasksByAssignedTo_ShouldReturnTasks() throws Exception {
        when(taskService.getTasksByAssignedTo(eq(2L), any(Pageable.class)))
                .thenReturn(createTaskPage());

        mockMvc.perform(get("/api/tasks/assigned-to/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].taskId").value(1));

        verify(taskService).getTasksByAssignedTo(eq(2L), any(Pageable.class));
    }

    @Test
    void getTasksByAssignedBy_ShouldReturnTasks() throws Exception {
        when(taskService.getTasksByAssignedBy(eq(1L), any(Pageable.class)))
                .thenReturn(createTaskPage());

        mockMvc.perform(get("/api/tasks/assigned-by/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].taskId").value(1));

        verify(taskService).getTasksByAssignedBy(eq(1L), any(Pageable.class));
    }

    @Test
    void searchTasks_ShouldReturnFilteredTasks() throws Exception {
        when(taskService.searchTasks(eq(status), eq(priority), eq(2L), any(Pageable.class)))
                .thenReturn(createTaskPage());

        mockMvc.perform(get("/api/tasks/search")
                        .param("status", status.name())
                        .param("priority", priority.name())
                        .param("assignedTo", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].taskId").value(1));

        verify(taskService).searchTasks(eq(status), eq(priority), eq(2L), any(Pageable.class));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 101})
    void searchTasks_WithInvalidSize_ShouldReturnBadRequest(int size) throws Exception {
        mockMvc.perform(get("/api/tasks/search")
                        .param("size", String.valueOf(size)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Page size must be between 1 and 100"));

        verifyNoInteractions(taskService);
    }

    @Test
    void getTasksByStatus_WithInvalidStatus_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get("/api/tasks/status/INVALID_STATUS"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }
}
