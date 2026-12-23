package com.example.task_management.service;

import com.example.task_management.dto.MockEmailRequest;
import com.example.task_management.model.EmailJob;
import com.example.task_management.model.EmailJobStatus;
import com.example.task_management.repository.EmailJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class EmailJobWorker {

    private static final Logger log = LoggerFactory.getLogger(EmailJobWorker.class);
    public static final int MAX_ATTEMPTS = 5;

    private final EmailJobRepository emailJobRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String mockEmailUrl;

    public EmailJobWorker(
            EmailJobRepository emailJobRepository,
            ObjectMapper objectMapper,
            @Value("${app.email.mock-url:http://127.0.0.1:8081/mock/email}") String mockEmailUrl) {
        this.emailJobRepository = emailJobRepository;
        this.objectMapper = objectMapper;
        this.mockEmailUrl = mockEmailUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Scheduled(fixedDelay = 1000)
    public void processPendingJobs() {
        List<EmailJob> dueJobs = emailJobRepository
                .findTop10ByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(
                        EmailJobStatus.PENDING,
                        LocalDateTime.now()
                );

        for (EmailJob job : dueJobs) {
            processSingleJob(job);
        }
    }

    void processSingleJob(EmailJob job) {
        try {
            MockEmailRequest payload = new MockEmailRequest();
            payload.setTo(job.getRecipientEmail());
            payload.setSubject(job.getSubject());
            payload.setBody(job.getBody());

            String json = objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(mockEmailUrl))
                    .header("Content-Type", "application/json")
                    .header("Idempotency-Key", String.valueOf(job.getId()))
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                job.setStatus(EmailJobStatus.DONE);
                job.setLastError(null);
                emailJobRepository.save(job);
                log.info("Email job {} completed (DONE). TaskId={}, To={}",
                        job.getId(), job.getTaskId(), job.getRecipientEmail());
            } else {
                handleFailure(job, "HTTP " + response.statusCode() + ": " + response.body());
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            handleFailure(job, "Interrupted: " + ex.getMessage());
        } catch (Exception ex) {
            handleFailure(job, ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }

    private void handleFailure(EmailJob job, String error) {
        int nextAttempts = job.getAttempts() + 1;
        job.setAttempts(nextAttempts);
        job.setLastError(error);

        if (nextAttempts >= MAX_ATTEMPTS) {
            job.setStatus(EmailJobStatus.DEAD);
            emailJobRepository.save(job);
            log.error("Email job {} marked DEAD after {} attempts. Last error: {}",
                    job.getId(), nextAttempts, error);
        } else {
            long backoffSeconds = 1L << nextAttempts; // 2^attempts seconds: 2, 4, 8, 16
            LocalDateTime nextAttempt = LocalDateTime.now().plusSeconds(backoffSeconds);
            job.setNextAttemptAt(nextAttempt);
            emailJobRepository.save(job);
            log.warn("Email job {} failed (attempt {}/{}). Next retry in {}s at {}. Error: {}",
                    job.getId(), nextAttempts, MAX_ATTEMPTS, backoffSeconds, nextAttempt, error);
        }
    }
}
