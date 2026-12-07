
package com.example.task_management.repository.jpa;

import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.repository.TaskRepository;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@Profile("postgres")
public class JpaTaskRepositoryAdapter implements TaskRepository {

    private final SpringDataTaskRepository jpaRepository;

    public JpaTaskRepositoryAdapter(
            SpringDataTaskRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Task save(Task task) {
        return jpaRepository.save(task);
    }

    @Override
    public List<Task> findAll() {
        return jpaRepository.findAll();
    }

    @Override
    public Optional<Task> findById(Long taskId) {
        return jpaRepository.findById(taskId);
    }

    @Override
    public List<Task> findByAssignedTo(Long userId) {
        return jpaRepository.findByAssignedTo_UserId(userId);
    }

    @Override
    public List<Task> findByAssignedBy(Long userId) {
        return jpaRepository.findByAssignedBy_UserId(userId);
    }

    @Override
    public List<Task> findByStatus(TaskStatus status) {
        return jpaRepository.findByStatus(status);
    }

    @Override
    public List<Task> findByPriority(TaskPriority priority) {
        return jpaRepository.findByPriority(priority);
    }

    @Override
    public boolean deleteById(Long taskId) {

        if (!jpaRepository.existsById(taskId)) {
            return false;
        }

        jpaRepository.deleteById(taskId);
        return true;
    }

    @Override
    public boolean existsByAssignedTo(Long userId) {
        return jpaRepository.existsByAssignedTo_UserId(userId);
    }

    @Override
    public boolean existsByAssignedBy(Long userId) {
        return jpaRepository.existsByAssignedBy_UserId(userId);
    }

    @Override
    public boolean existsByAssignedTo_UserIdAndStatusIn(
            Long userId,
            List<TaskStatus> statuses) {

        return jpaRepository
                .existsByAssignedTo_UserIdAndStatusIn(userId, statuses);
    }

    @Override
    public boolean existsByAssignedToOrAssignedBy(Long userId) {
        return jpaRepository
                .existsByAssignedTo_UserIdOrAssignedBy_UserId(
                        userId, userId
                );
    }
}
