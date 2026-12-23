package com.example.task_management.service;

import com.example.task_management.dto.TaskRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class RequestHashService {

    private final ObjectMapper objectMapper;

    public RequestHashService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String generateHash(TaskRequest request) {

        try {
            byte[] requestBytes =
                    objectMapper.writeValueAsBytes(request);

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hashBytes = digest.digest(requestBytes);

            return HexFormat.of().formatHex(hashBytes);

        } catch (JacksonException ex) {
            throw new IllegalStateException(
                    "Unable to serialize task request", ex);

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable", ex);
        }
    }
}

