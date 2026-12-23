package com.example.task_management;

import com.example.task_management.dto.TaskRequest;
import com.example.task_management.model.EmailJob;
import com.example.task_management.model.EmailJobStatus;
import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.model.User;
import com.example.task_management.repository.EmailJobRepository;
import com.example.task_management.repository.jpa.SpringDataTaskRepository;
import com.example.task_management.repository.jpa.SpringDataUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "postgres"})
@Transactional
class SystemDesignSecurityAndDay2Test {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private SpringDataUserRepository userRepository;

    @Autowired
    private SpringDataTaskRepository taskRepository;

    @Autowired
    private EmailJobRepository emailJobRepository;

    @Value("${jwt.issuer}")
    private String issuer;

    private User userA;
    private User userB;
    private Task taskA;
    private Task taskB;

    @BeforeEach
    void setUp() {
        userA = createUser("UserA", "usera_" + UUID.randomUUID() + "@example.com");
        userB = createUser("UserB", "userb_" + UUID.randomUUID() + "@example.com");
        taskA = createTask(userA, userA, "Task A1", TaskStatus.NOT_STARTED);
        taskB = createTask(userB, userB, "Task B1", TaskStatus.IN_PROGRESS);
    }

    private User createUser(String name, String email) {
        User u = new User();
        u.setUserName(name);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode("Password@123"));
        u.setActive(true);
        return userRepository.save(u);
    }

    private Task createTask(User owner, User assignee, String title, TaskStatus status) {
        Task t = new Task();
        t.setTitle(title);
        t.setDescription("Description for " + title);
        t.setDueDate(LocalDate.now().plusDays(7));
        t.setAssignedBy(owner);
        t.setAssignedTo(assignee);
        t.setPriority(TaskPriority.MEDIUM);
        t.setStatus(status);
        return taskRepository.save(t);
    }

    private String mintToken(String subject, String tokenIssuer, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(tokenIssuer)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(subject)
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String validTokenFor(User user) {
        Instant now = Instant.now();
        return mintToken(user.getUserId().toString(), issuer, now, now.plus(15, ChronoUnit.MINUTES));
    }

    // ---------------------------------------------------------
    // Day 1: JWT Validation & Public Endpoints
    // ---------------------------------------------------------

    @Test
    void actuatorHealth_ShouldBeOpenWithoutToken() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void login_ShouldReturnValidRs256Jwt() throws Exception {
        String body = """
                {"email":"%s","password":"Password@123"}
                """.formatted(userA.getEmail());

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn().getResponse().getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        String token = json.get("accessToken").asText();

        mockMvc.perform(get("/api/tasks/" + taskA.getTaskId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(taskA.getTaskId()));
    }

    @Test
    void missingToken_ShouldReturn401WithJsonBody() throws Exception {
        mockMvc.perform(get("/api/tasks/" + taskA.getTaskId()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void expiredToken_ShouldReturn401WithJsonBody() throws Exception {
        Instant past = Instant.now().minus(30, ChronoUnit.MINUTES);
        String expiredToken = mintToken(
                userA.getUserId().toString(),
                issuer,
                past,
                past.plus(15, ChronoUnit.MINUTES)
        );

        mockMvc.perform(get("/api/tasks/" + taskA.getTaskId())
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void wrongIssuerToken_ShouldReturn401WithJsonBody() throws Exception {
        Instant now = Instant.now();
        String wrongIssuerToken = mintToken(
                userA.getUserId().toString(),
                "wrong-issuer-api",
                now,
                now.plus(15, ChronoUnit.MINUTES)
        );

        mockMvc.perform(get("/api/tasks/" + taskA.getTaskId())
                        .header("Authorization", "Bearer " + wrongIssuerToken))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void tamperedToken_ShouldReturn401WithJsonBody() throws Exception {
        String valid = validTokenFor(userA);
        String tampered = valid.substring(0, valid.length() - 4) + "AAAA";

        mockMvc.perform(get("/api/tasks/" + taskA.getTaskId())
                        .header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    // ---------------------------------------------------------
    // Day 1: Ownership Authorization (403)
    // ---------------------------------------------------------

    @Test
    void userA_CannotUpdateOrDeleteUserBTask_ShouldReturn403() throws Exception {
        String tokenA = validTokenFor(userA);

        TaskRequest updateReq = new TaskRequest();
        updateReq.setTitle("Hacked title");
        updateReq.setDescription("Attempted overwrite");
        updateReq.setDueDate(LocalDate.now().plusDays(5));
        updateReq.setAssignedBy(userB.getUserId());
        updateReq.setAssignedTo(userB.getUserId());
        updateReq.setPriority(TaskPriority.HIGH);
        updateReq.setStatus(TaskStatus.COMPLETED);

        mockMvc.perform(put("/api/tasks/" + taskB.getTaskId())
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(patch("/api/tasks/" + taskB.getTaskId())
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hacked patch\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(delete("/api/tasks/" + taskB.getTaskId())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void userA_CanUpdateAndDeleteOwnTask() throws Exception {
        String tokenA = validTokenFor(userA);

        mockMvc.perform(patch("/api/tasks/" + taskA.getTaskId())
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Updated by Owner\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated by Owner"));

        mockMvc.perform(delete("/api/tasks/" + taskA.getTaskId())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());
    }

    // ---------------------------------------------------------
    // Day 2: Idempotency + Outbox Job Creation
    // ---------------------------------------------------------

    @Test
    void createTask_IsIdempotentAndCreatesOutboxEmailJob() throws Exception {
        String tokenA = validTokenFor(userA);
        String key = UUID.randomUUID().toString();
        long taskCountBefore = taskRepository.count();
        long jobCountBefore = emailJobRepository.count();

        TaskRequest req = new TaskRequest();
        req.setTitle("Idempotent Task");
        req.setDescription("Created once");
        req.setDueDate(LocalDate.now().plusDays(5));
        req.setAssignedBy(userA.getUserId());
        req.setAssignedTo(userB.getUserId());
        req.setPriority(TaskPriority.HIGH);
        req.setStatus(TaskStatus.NOT_STARTED);

        String body = objectMapper.writeValueAsString(req);

        String res1 = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + tokenA)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String res2 = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + tokenA)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long id1 = objectMapper.readTree(res1).get("taskId").asLong();
        long id2 = objectMapper.readTree(res2).get("taskId").asLong();
        assertEquals(id1, id2);
        assertEquals(taskCountBefore + 1, taskRepository.count());
        assertEquals(jobCountBefore + 1, emailJobRepository.count());

        // Same key with different body -> 422
        req.setTitle("Different Body");
        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + tokenA)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity());
    }

    // ---------------------------------------------------------
    // Day 2: Cursor Pagination
    // ---------------------------------------------------------

    @Test
    void cursorPagination_ShouldReturnNewestFirstWithStatusFilter() throws Exception {
        String tokenA = validTokenFor(userA);
        Task t1 = createTask(userA, userA, "Cursor 1", TaskStatus.NOT_STARTED);
        Task t2 = createTask(userA, userA, "Cursor 2", TaskStatus.NOT_STARTED);
        Task t3 = createTask(userA, userA, "Cursor 3", TaskStatus.NOT_STARTED);

        String page1 = mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("status", "NOT_STARTED")
                        .param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].taskId").value(t3.getTaskId()))
                .andExpect(jsonPath("$.items[1].taskId").value(t2.getTaskId()))
                .andExpect(jsonPath("$.nextCursor").value(String.valueOf(t2.getTaskId())))
                .andReturn().getResponse().getContentAsString();

        String cursor = objectMapper.readTree(page1).get("nextCursor").asText();

        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("status", "NOT_STARTED")
                        .param("limit", "2")
                        .param("after", cursor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].taskId").value(t1.getTaskId()));
    }

    // ---------------------------------------------------------
    // Day 2: Admin DLQ List & Retry
    // ---------------------------------------------------------

    @Test
    void adminJobs_ShouldListDeadJobsAndRetryToPending() throws Exception {
        String tokenA = validTokenFor(userA);

        EmailJob deadJob = new EmailJob();
        deadJob.setTaskId(taskA.getTaskId());
        deadJob.setRecipientEmail(userA.getEmail());
        deadJob.setSubject("Dead Job");
        deadJob.setBody("Failed 5 times");
        deadJob.setStatus(EmailJobStatus.DEAD);
        deadJob.setAttempts(5);
        deadJob.setNextAttemptAt(LocalDateTime.now().minusMinutes(1));
        deadJob.setLastError("HTTP 500: Simulated failure");
        deadJob = emailJobRepository.save(deadJob);

        mockMvc.perform(get("/api/admin/jobs")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("status", "DEAD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + deadJob.getId() + ")].status").value("DEAD"));

        mockMvc.perform(post("/api/admin/jobs/" + deadJob.getId() + "/retry")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(deadJob.getId()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.attempts").value(0));

        List<EmailJob> remaining = emailJobRepository.findByStatusOrderByIdDesc(EmailJobStatus.DEAD);
        assertTrue(remaining.isEmpty());
    }
}
