package com.example.task_management.controller;

import com.example.task_management.dto.MockEmailRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/mock")
public class MockEmailController {

    private static final Logger log =
            LoggerFactory.getLogger(MockEmailController.class);

    private final Set<String> processedKeys =
            ConcurrentHashMap.newKeySet();

    private volatile double failureRate;
    private volatile long delayMs;

    public MockEmailController(
            @Value("${mock.failure-rate:0.3}") double failureRate,
            @Value("${mock.delay-ms:3000}") long delayMs) {
        this.failureRate = failureRate;
        this.delayMs = delayMs;
    }

    @PostMapping("/email")
    public ResponseEntity<String> sendEmail(
            @RequestHeader("Idempotency-Key") String key,
            @RequestBody MockEmailRequest request) {

        // Ignore keys that have already been successfully processed
        if (processedKeys.contains(key)) {
            log.info("Duplicate email request ignored. Key: {}", key);
            return ResponseEntity.ok("Email already processed");
        }

        if (delayMs > 0) {
            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("Email processing interrupted");
            }
        }

        // Simulate random provider failure before marking key as processed
        if (Math.random() < failureRate) {
            log.warn("Mock email provider failure. Key: {}, To: {}, failureRate: {}",
                    key, request.getTo(), failureRate);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Simulated email provider failure");
        }

        // Only mark key as processed on success so failed attempts can be retried
        if (!processedKeys.add(key)) {
            log.info("Duplicate email request ignored. Key: {}", key);
            return ResponseEntity.ok("Email already processed");
        }

        log.info(
                "Mock email sent. Key: {}, To: {}, Subject: {}",
                key,
                request.getTo(),
                request.getSubject()
        );

        return ResponseEntity.ok("Email sent successfully");
    }

    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getConfig() {
        return ResponseEntity.ok(Map.of(
                "failureRate", failureRate,
                "delayMs", delayMs,
                "processedKeysCount", processedKeys.size()
        ));
    }

    @PostMapping("/config")
    public ResponseEntity<Map<String, Object>> updateConfig(
            @RequestParam(required = false) Double failureRate,
            @RequestParam(required = false) Long delayMs) {

        if (failureRate != null) {
            if (failureRate < 0.0 || failureRate > 1.0) {
                throw new IllegalArgumentException("failureRate must be between 0.0 and 1.0");
            }
            this.failureRate = failureRate;
        }
        if (delayMs != null) {
            if (delayMs < 0) {
                throw new IllegalArgumentException("delayMs cannot be negative");
            }
            this.delayMs = delayMs;
        }

        log.info("Mock email config updated. failureRate={}, delayMs={}", this.failureRate, this.delayMs);

        return getConfig();
    }
}
