
package com.example.task_management.repository.jpa;

import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.repository.TaskRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
    public Page<Task> findAll(Pageable pageable) {
        return jpaRepository.findAll(pageable);
    }

    @Override
    public Optional<Task> findById(Long taskId) {
        return jpaRepository.findById(taskId);
    }

    @Override
    public List<Task> findTasksWithCursor(
            TaskStatus status, Long afterId, Pageable pageable) {
        return jpaRepository.findTasksWithCursor(status, afterId, pageable);
    }

    @Override
    public Page<Task> findByAssignedTo(
            Long userId, Pageable pageable) {
        return jpaRepository.findByAssignedTo_UserId(
                userId, pageable);
    }

    @Override
    public Page<Task> findByAssignedBy(
            Long userId, Pageable pageable) {
        return jpaRepository.findByAssignedBy_UserId(
                userId, pageable);
    }

    @Override
    public Page<Task> findByStatus(
            TaskStatus status, Pageable pageable) {
        return jpaRepository.findByStatus(status, pageable);
    }

    @Override
    public Page<Task> findByPriority(
            TaskPriority priority, Pageable pageable) {
        return jpaRepository.findByPriority(priority, pageable);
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
                .existsByAssignedTo_UserIdAndStatusIn(
                        userId, statuses);
    }

    @Override
    public boolean existsByAssignedToOrAssignedBy(Long userId) {
        return jpaRepository
                .existsByAssignedTo_UserIdOrAssignedBy_UserId(
                        userId, userId);
    }

    @Override
    public Page<Task> searchTasks(
            TaskStatus status,
            TaskPriority priority,
            Long assignedTo,
            Pageable pageable) {

        return jpaRepository.searchTasks(
                status, priority, assignedTo, pageable);
    }
}
