package com.example.task_management.service;

import com.example.task_management.model.EmailJob;
import com.example.task_management.model.EmailJobStatus;
import com.example.task_management.repository.EmailJobRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailJobWorkerTest {

    @Mock
    private EmailJobRepository emailJobRepository;

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private String startMockServer(int statusCode, AtomicReference<String> receivedKey) throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/mock/email", exchange -> {
            receivedKey.set(exchange.getRequestHeaders().getFirst("Idempotency-Key"));
            byte[] body = "ok".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(statusCode, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/mock/email";
    }

    private EmailJob buildJob(long id, int attempts) {
        EmailJob job = new EmailJob();
        job.setId(id);
        job.setTaskId(1L);
        job.setRecipientEmail("user@example.com");
        job.setSubject("Hello");
        job.setBody("Body");
        job.setStatus(EmailJobStatus.PENDING);
        job.setAttempts(attempts);
        job.setNextAttemptAt(LocalDateTime.now().minusSeconds(1));
        return job;
    }

    @Test
    void processSingleJob_Success_ShouldSendJobIdAsIdempotencyKeyAndMarkDone() throws Exception {
        AtomicReference<String> receivedKey = new AtomicReference<>();
        String url = startMockServer(200, receivedKey);
        EmailJobWorker worker = new EmailJobWorker(emailJobRepository, new ObjectMapper(), url);

        EmailJob job = buildJob(42L, 0);
        worker.processSingleJob(job);

        assertEquals("42", receivedKey.get());
        assertEquals(EmailJobStatus.DONE, job.getStatus());
        assertNull(job.getLastError());
        verify(emailJobRepository).save(job);
    }

    @Test
    void processSingleJob_Failure_ShouldBackoffExponentiallyAndMarkDeadOnFifthAttempt() throws Exception {
        AtomicReference<String> receivedKey = new AtomicReference<>();
        String url = startMockServer(500, receivedKey);
        EmailJobWorker worker = new EmailJobWorker(emailJobRepository, new ObjectMapper(), url);

        EmailJob job = buildJob(77L, 0);

        // Attempt 1 -> backoff 2s
        LocalDateTime before1 = LocalDateTime.now();
        worker.processSingleJob(job);
        assertEquals(EmailJobStatus.PENDING, job.getStatus());
        assertEquals(1, job.getAttempts());
        long delay1 = Duration.between(before1, job.getNextAttemptAt()).getSeconds();
        assertTrue(delay1 >= 1 && delay1 <= 3, "Expected ~2s backoff, got " + delay1);

        // Attempt 2 -> backoff 4s
        LocalDateTime before2 = LocalDateTime.now();
        worker.processSingleJob(job);
        assertEquals(2, job.getAttempts());
        long delay2 = Duration.between(before2, job.getNextAttemptAt()).getSeconds();
        assertTrue(delay2 >= 3 && delay2 <= 5, "Expected ~4s backoff, got " + delay2);

        // Attempts 3, 4 -> still PENDING
        worker.processSingleJob(job);
        assertEquals(3, job.getAttempts());
        assertEquals(EmailJobStatus.PENDING, job.getStatus());

        worker.processSingleJob(job);
        assertEquals(4, job.getAttempts());
        assertEquals(EmailJobStatus.PENDING, job.getStatus());

        // Attempt 5 -> DEAD
        worker.processSingleJob(job);
        assertEquals(5, job.getAttempts());
        assertEquals(EmailJobStatus.DEAD, job.getStatus());
        assertNotNull(job.getLastError());
    }
}
