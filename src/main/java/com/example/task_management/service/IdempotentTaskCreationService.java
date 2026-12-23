
package com.example.task_management.service;

import com.example.task_management.dto.TaskRequest;
import com.example.task_management.dto.TaskResponse;
import com.example.task_management.exception.IdempotencyKeyReuseException;
import com.example.task_management.model.IdempotencyRecord;
import com.example.task_management.repository.IdempotencyRecordRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class IdempotentTaskCreationService {

    private final TaskService taskService;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final RequestHashService requestHashService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    public IdempotentTaskCreationService(
            TaskService taskService,
            IdempotencyRecordRepository idempotencyRepository,
            RequestHashService requestHashService,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager
    ) {
        this.taskService = taskService;
        this.idempotencyRepository = idempotencyRepository;
        this.requestHashService = requestHashService;
        this.objectMapper = objectMapper;
        this.transactionTemplate =
                new TransactionTemplate(transactionManager);
    }

    public TaskResponse createTask(String key, TaskRequest request) {

        UUID idempotencyKey = validateKey(key);

        String requestHash =
                requestHashService.generateHash(request);

        try {

            return transactionTemplate.execute(status -> {

                Optional<IdempotencyRecord> existing =
                        idempotencyRepository.findByIdempotencyKey(
                                idempotencyKey
                        );

                if (existing.isPresent()) {

                    IdempotencyRecord record = existing.get();

                    // Check whether the key is still valid.
                    if (record.getExpiresAt().isAfter(LocalDateTime.now())) {

                        // Same key but different request body.
                        if (!record.getRequestHash().equals(requestHash)) {

                            throw new IdempotencyKeyReuseException(
                                    "Idempotency key was already used with a different request"
                            );
                        }

                        // Same key and same request:
                        // Return the original response.
                        return deserializeResponse(
                                record.getResponseBody()
                        );
                    }

                    // Expired key: delete the old record.
                    idempotencyRepository.deleteByIdempotencyKey(
                            idempotencyKey
                    );

                    idempotencyRepository.flush();
                }

                // Create the task using existing business logic.
                TaskResponse response =
                        taskService.createTask(request);

                // Store the idempotency record.
                IdempotencyRecord record = new IdempotencyRecord();

                record.setIdempotencyKey(idempotencyKey);

                record.setRequestHash(requestHash);

                record.setResponseBody(
                        serializeResponse(response)
                );

                // Key expires after 24 hours.
                record.setExpiresAt(
                        LocalDateTime.now().plusHours(24)
                );

                // Flush immediately to enforce the unique constraint.
                idempotencyRepository.saveAndFlush(record);

                return response;
            });

        } catch (DataIntegrityViolationException ex) {

            // The failed transaction has rolled back.
            // Check whether another concurrent request created the record.

            return getExistingResponse(
                    idempotencyKey,
                    requestHash,
                    ex
            );
        }
    }

    private TaskResponse getExistingResponse(
            UUID key,
            String requestHash,
            DataIntegrityViolationException originalException
    ) {

        Optional<IdempotencyRecord> existing =
                idempotencyRepository.findByIdempotencyKey(key);

        if (existing.isEmpty()) {
            throw originalException;
        }

        IdempotencyRecord record = existing.get();

        if (!record.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw originalException;
        }

        if (!record.getRequestHash().equals(requestHash)) {

            throw new IdempotencyKeyReuseException(
                    "Idempotency key was already used with a different request"
            );
        }

        return deserializeResponse(record.getResponseBody());
    }

    private UUID validateKey(String key) {

        try {

            UUID uuid = UUID.fromString(key);

            if (!uuid.toString().equalsIgnoreCase(key)) {

                throw new IllegalArgumentException(
                        "Idempotency-Key must be a valid UUID"
                );
            }

            return uuid;

        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException(
                    "Idempotency-Key must be a valid UUID"
            );
        }
    }

    private String serializeResponse(TaskResponse response) {

        try {

            return objectMapper.writeValueAsString(response);

        } catch (JacksonException ex) {

            throw new IllegalStateException(
                    "Unable to serialize task response",
                    ex
            );
        }
    }

    private TaskResponse deserializeResponse(String responseBody) {

        try {

            return objectMapper.readValue(
                    responseBody,
                    TaskResponse.class
            );

        } catch (JacksonException ex) {

            throw new IllegalStateException(
                    "Unable to deserialize stored task response",
                    ex
            );
        }
    }
}
