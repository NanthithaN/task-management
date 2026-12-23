package com.example.task_management.repository;

import com.example.task_management.model.EmailJob;
import com.example.task_management.model.EmailJobStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface EmailJobRepository extends JpaRepository<EmailJob, Long> {

    List<EmailJob> findTop10ByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(
            EmailJobStatus status,
            LocalDateTime now
    );

    List<EmailJob> findByStatusOrderByIdDesc(EmailJobStatus status);

    List<EmailJob> findAllByOrderByIdDesc();
}
