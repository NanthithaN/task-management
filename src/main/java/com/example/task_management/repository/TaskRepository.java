
package com.example.task_management.repository;

import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends UserTaskQueryRepository {

    Task save(Task task);

    Page<Task> findAll(Pageable pageable);

    Optional<Task> findById(Long taskId);

    List<Task> findTasksWithCursor(
            TaskStatus status,
            Long afterId,
            Pageable pageable
    );

    Page<Task> findByAssignedTo(
            Long userId,
            Pageable pageable
    );

    Page<Task> findByAssignedBy(
            Long userId,
            Pageable pageable
    );

    Page<Task> findByStatus(
            TaskStatus status,
            Pageable pageable
    );

    Page<Task> findByPriority(
            TaskPriority priority,
            Pageable pageable
    );

    boolean deleteById(Long taskId);

    boolean existsByAssignedTo(Long userId);

    boolean existsByAssignedBy(Long userId);

    Page<Task> searchTasks(
            TaskStatus status,
            TaskPriority priority,
            Long assignedTo,
            Pageable pageable
    );
}
