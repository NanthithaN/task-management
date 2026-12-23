package com.example.task_management.controller;

import com.example.task_management.dto.EmailJobResponse;
import com.example.task_management.exception.ResourceNotFoundException;
import com.example.task_management.model.EmailJob;
import com.example.task_management.model.EmailJobStatus;
import com.example.task_management.repository.EmailJobRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/admin/jobs")
public class AdminJobController {

    private final EmailJobRepository emailJobRepository;

    public AdminJobController(EmailJobRepository emailJobRepository) {
        this.emailJobRepository = emailJobRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<EmailJobResponse>> getJobs(
            @RequestParam(required = false) EmailJobStatus status) {

        List<EmailJob> jobs = (status != null)
                ? emailJobRepository.findByStatusOrderByIdDesc(status)
                : emailJobRepository.findAllByOrderByIdDesc();

        List<EmailJobResponse> responses = jobs.stream()
                .map(EmailJobResponse::from)
                .toList();

        return ResponseEntity.ok(responses);
    }

    @PostMapping("/{id}/retry")
    @Transactional
    public ResponseEntity<EmailJobResponse> retryJob(@PathVariable Long id) {
        EmailJob job = emailJobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Email job not found with id: " + id));

        job.setStatus(EmailJobStatus.PENDING);
        job.setAttempts(0);
        job.setNextAttemptAt(LocalDateTime.now());
        job.setLastError(null);

        EmailJob saved = emailJobRepository.save(job);
        return ResponseEntity.ok(EmailJobResponse.from(saved));
    }
}
