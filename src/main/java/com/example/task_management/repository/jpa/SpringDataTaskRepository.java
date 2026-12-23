
package com.example.task_management.repository.jpa;

import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface SpringDataTaskRepository
        extends JpaRepository<Task, Long> {

    Page<Task> findByAssignedTo_UserId(
            Long userId,
            Pageable pageable
    );

    Page<Task> findByAssignedBy_UserId(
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

    boolean existsByAssignedTo_UserId(Long userId);

    boolean existsByAssignedBy_UserId(Long userId);

    boolean existsByAssignedTo_UserIdAndStatusIn(
            Long userId,
            List<TaskStatus> statuses
    );

    boolean existsByAssignedTo_UserIdOrAssignedBy_UserId(
            Long assignedToId,
            Long assignedById
    );

    @Query("""
    SELECT t FROM Task t
    WHERE (:status IS NULL OR t.status = :status)
    AND (:afterId IS NULL OR t.id < :afterId)
    ORDER BY t.id DESC
    """)
    List<Task> findTasksWithCursor(
            @Param("status") TaskStatus status,
            @Param("afterId") Long afterId,
            Pageable pageable
    );

    @Query("""
    SELECT t FROM Task t
    WHERE (:status IS NULL OR t.status = :status)
    AND (:priority IS NULL OR t.priority = :priority)
    AND (:assignedTo IS NULL OR t.assignedTo.userId = :assignedTo)
    """)
    Page<Task> searchTasks(
            @Param("status") TaskStatus status,
            @Param("priority") TaskPriority priority,
            @Param("assignedTo") Long assignedTo,
            Pageable pageable
    );
}
