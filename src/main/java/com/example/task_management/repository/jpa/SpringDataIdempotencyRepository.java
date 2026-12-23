
package com.example.task_management.repository.jpa;

import com.example.task_management.model.IdempotencyRecord;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SpringDataIdempotencyRepository
        extends JpaRepository<IdempotencyRecord, Long> {

    Optional<IdempotencyRecord> findByIdempotencyKey(UUID idempotencyKey);
}
