package com.example.task_management.repository;

import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;

import java.util.List;
import java.util.Optional;

public interface TaskRepository {

    Task save(Task task);

    List<Task> findAll();

    Optional<Task> findById(Long taskId);

    List<Task> findByAssignedTo(Long userId);

    List<Task> findByAssignedBy(Long userId);

    List<Task> findByStatus(TaskStatus status);

    List<Task> findByPriority(TaskPriority priority);

    boolean deleteById(Long taskId);

    boolean existsByAssignedTo(Long userId);

    boolean existsByAssignedBy(Long userId);

    boolean existsByAssignedTo_UserIdAndStatusIn(
            Long userId,
            List<TaskStatus> statuses
    );
    boolean existsByAssignedToOrAssignedBy(Long userId);
}
