
package com.example.task_management.repository.jpa;

import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataTaskRepository
        extends JpaRepository<Task, Long> {

    List<Task> findByAssignedTo_UserId(Long userId);

    List<Task> findByAssignedBy_UserId(Long userId);

    List<Task> findByStatus(TaskStatus status);

    List<Task> findByPriority(TaskPriority priority);

    boolean existsByAssignedTo_UserId(Long userId);

    boolean existsByAssignedBy_UserId(Long userId);

    boolean existsByAssignedTo_UserIdAndStatusIn(
            Long userId,
            List<TaskStatus> statuses);

    boolean existsByAssignedTo_UserIdOrAssignedBy_UserId(
            Long assignedToId,
            Long assignedById
    );
}
