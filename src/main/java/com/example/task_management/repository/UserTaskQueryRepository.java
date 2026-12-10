
package com.example.task_management.repository;

import com.example.task_management.model.TaskStatus;

import java.util.List;

public interface UserTaskQueryRepository {

    boolean existsByAssignedTo_UserIdAndStatusIn(
            Long userId,
            List<TaskStatus> statuses
    );

    boolean existsByAssignedToOrAssignedBy(Long userId);
}
