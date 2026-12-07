
package com.example.task_management.repository.impl;

import com.example.task_management.model.Task;
import com.example.task_management.model.TaskPriority;
import com.example.task_management.model.TaskStatus;
import com.example.task_management.repository.TaskRepository;

import org.springframework.stereotype.Repository;
import org.springframework.context.annotation.Profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

@Repository
@Profile("memory")
public class InMemoryTaskRepository implements TaskRepository {

    private final List<Task> tasks = new ArrayList<>();

    private final AtomicInteger taskIdCounter = new AtomicInteger(0);

    @Override
    public synchronized Task save(Task task) {

        if (task.getTaskId() == null) {
            task.setTaskId((long) taskIdCounter.incrementAndGet());
            tasks.add(task);
        } else {
            for (int i = 0; i < tasks.size(); i++) {
                if (tasks.get(i).getTaskId().equals(task.getTaskId())) {
                    tasks.set(i, task);
                    return task;
                }
            }
            tasks.add(task);
        }

        return task;
    }

    @Override
    public synchronized List<Task> findAll() {
        return new ArrayList<>(tasks);
    }

    @Override
    public synchronized Optional<Task> findById(Long taskId) {
        return tasks.stream()
                .filter(task -> task.getTaskId().equals(taskId))
                .findFirst();
    }

    @Override
    public synchronized List<Task> findByAssignedTo(Long userId) {
        return tasks.stream()
                .filter(task -> task.getAssignedTo().getUserId().equals(userId))
                .toList();
    }

    @Override
    public synchronized List<Task> findByAssignedBy(Long userId) {
        return tasks.stream()
                .filter(task -> task.getAssignedBy().getUserId().equals(userId))
                .toList();
    }

    @Override
    public synchronized List<Task> findByStatus(TaskStatus status) {
        return tasks.stream()
                .filter(task -> task.getStatus() == status)
                .toList();
    }

    @Override
    public synchronized List<Task> findByPriority(TaskPriority priority) {
        return tasks.stream()
                .filter(task -> task.getPriority() == priority)
                .toList();
    }

    @Override
    public synchronized boolean deleteById(Long taskId) {
        return tasks.removeIf(task -> task.getTaskId().equals(taskId));
    }
    @Override
    public synchronized boolean existsByAssignedTo(Long userId) {

        return tasks.stream()
                .anyMatch(task ->
                        task.getAssignedTo().getUserId().equals(userId));
    }

    @Override
    public synchronized boolean existsByAssignedBy(Long userId) {

        return tasks.stream()
                .anyMatch(task ->
                        task.getAssignedBy().getUserId().equals(userId));
    }

    @Override
    public synchronized boolean existsByAssignedTo_UserIdAndStatusIn(
            Long userId,
            List<TaskStatus> statuses) {

        return tasks.stream()
                .anyMatch(task ->
                        task.getAssignedTo() != null &&
                                task.getAssignedTo().getUserId().equals(userId) &&
                                statuses.contains(task.getStatus())
                );
    }
    @Override
    public synchronized boolean existsByAssignedToOrAssignedBy(Long userId) {
        return tasks.stream().anyMatch(task ->
                (task.getAssignedTo() != null &&
                        task.getAssignedTo().getUserId().equals(userId))
                        ||
                        (task.getAssignedBy() != null &&
                                task.getAssignedBy().getUserId().equals(userId))
        );
    }
}
