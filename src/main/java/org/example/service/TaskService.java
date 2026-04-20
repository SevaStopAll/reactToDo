package org.example.service;

import org.example.dto.TaskEvent;
import org.example.dto.TaskResponse;
import org.example.model.Task;
import org.example.repository.TaskRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

@Slf4j
@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskEventPublisher eventPublisher;

    public TaskService(TaskRepository taskRepository, TaskEventPublisher eventPublisher) {
        this.taskRepository = taskRepository;
        this.eventPublisher = eventPublisher;
    }

    // Get all tasks
    public Flux<Task> getAllTasks() {
        return taskRepository.findAll()
                .onErrorMap(e -> new TaskServiceException("Failed to retrieve all tasks", e));
    }

    // Get all tasks with pagination
    public Flux<Task> getAllTasks(int page, int size) {
        return taskRepository.findAllPaged(size, (long) page * size)
                .onErrorMap(e -> new TaskServiceException("Failed to retrieve all tasks", e));
    }

    // Get task by ID
    public Mono<Task> getTaskById(Long id) {
        return taskRepository.findById(id)
                .switchIfEmpty(Mono.error(new TaskNotFoundException("Task not found with id: " + id)))
                .onErrorMap(e -> new TaskServiceException("Failed to retrieve task with id: " + id, e));
    }

    // Create new task with validation
    public Mono<Task> createTask(Task task) {
        return validateTask(task)
                .flatMap(validTask -> {
                    validTask.setCreatedAt(LocalDateTime.now());
                    validTask.setUpdatedAt(LocalDateTime.now());
                    validTask.setStatus("PENDING"); // Default status
                    return taskRepository.save(validTask);
                })
                .doOnNext(saved -> eventPublisher.publish(TaskEvent.created(TaskResponse.fromEntity(saved))))
                .onErrorMap(e -> new TaskServiceException("Failed to create task", e));
    }

    // Update existing task
    public Mono<Task> updateTask(Long id, Task task) {
        return taskRepository.findById(id)
                .switchIfEmpty(Mono.error(new TaskNotFoundException("Task not found with id: " + id)))
                .flatMap(existingTask -> {
                    return validateTask(task)
                            .flatMap(validTask -> {
                                existingTask.setTitle(validTask.getTitle());
                                existingTask.setDescription(validTask.getDescription());
                                existingTask.setStatus(validTask.getStatus());
                                existingTask.setUpdatedAt(LocalDateTime.now());
                                return taskRepository.save(existingTask);
                            });
                })
                .doOnNext(saved -> eventPublisher.publish(TaskEvent.updated(TaskResponse.fromEntity(saved))))
                .onErrorMap(e -> new TaskServiceException("Failed to update task with id: " + id, e));
    }

    // Delete task
    public Mono<Void> deleteTask(Long id) {
        return taskRepository.findById(id)
                .switchIfEmpty(Mono.error(new TaskNotFoundException("Task not found with id: " + id)))
                .flatMap(task -> taskRepository.deleteById(id))
                .doOnSuccess(v -> eventPublisher.publish(TaskEvent.deleted(id)))
                .onErrorMap(e -> new TaskServiceException("Failed to delete task with id: " + id, e));
    }

    // Get tasks by status
    public Flux<Task> getTasksByStatus(String status) {
        return validateStatus(status)
                .flatMapMany(validStatus -> taskRepository.findByStatus(validStatus))
                .onErrorMap(e -> new TaskServiceException("Failed to retrieve tasks by status: " + status, e));
    }

    // Get tasks by status with pagination
    public Flux<Task> getTasksByStatus(String status, int page, int size) {
        return validateStatus(status)
                .flatMapMany(validStatus -> taskRepository.findByStatusPaged(validStatus, size, (long) page * size))
                .onErrorMap(e -> new TaskServiceException("Failed to retrieve tasks by status: " + status, e));
    }

    // Search tasks by title or description
    public Flux<Task> searchTasks(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return Flux.error(new TaskValidationException("Search term cannot be empty"));
        }
        
        return taskRepository.searchTasks(searchTerm.trim())
                .onErrorMap(e -> new TaskServiceException("Failed to search tasks with term: " + searchTerm, e));
    }

    // Search tasks with pagination
    public Flux<Task> searchTasks(String searchTerm, int page, int size) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return Flux.error(new TaskValidationException("Search term cannot be empty"));
        }

        return taskRepository.searchTasksPaged(searchTerm.trim(), size, (long) page * size)
                .onErrorMap(e -> new TaskServiceException("Failed to search tasks with term: " + searchTerm, e));
    }

    // Update task status with business logic
    public Mono<Task> updateTaskStatus(Long id, String newStatus) {
        return validateStatus(newStatus)
                .flatMap(validStatus -> 
                    taskRepository.findById(id)
                        .switchIfEmpty(Mono.error(new TaskNotFoundException("Task not found with id: " + id)))
                        .flatMap(task -> {
                            String oldStatus = task.getStatus();
                            task.setStatus(validStatus);
                            task.setUpdatedAt(LocalDateTime.now());
                            
                            return taskRepository.save(task)
                                    .doOnNext(updatedTask -> {
                                        log.info("Task status updated from '{}' to '{}' for task id: {}",
                                                oldStatus, validStatus, id);
                                        eventPublisher.publish(TaskEvent.statusChanged(TaskResponse.fromEntity(updatedTask)));
                                    });
                        })
                )
                .onErrorMap(e -> new TaskServiceException("Failed to update task status for id: " + id, e));
    }

    // Get pending tasks ordered by creation date
    public Flux<Task> getPendingTasks() {
        return taskRepository.findPendingTasksOrderByCreatedAt()
                .onErrorMap(e -> new TaskServiceException("Failed to retrieve pending tasks", e));
    }

    // Get pending tasks with pagination
    public Flux<Task> getPendingTasks(int page, int size) {
        return taskRepository.findPendingTasksPaged(size, (long) page * size)
                .onErrorMap(e -> new TaskServiceException("Failed to retrieve pending tasks", e));
    }

    // Get recently updated tasks (last 24 hours)
    public Flux<Task> getRecentlyUpdatedTasks() {
        return taskRepository.findRecentlyUpdatedTasks()
                .onErrorMap(e -> new TaskServiceException("Failed to retrieve recently updated tasks", e));
    }

    // Get recently updated tasks with pagination
    public Flux<Task> getRecentlyUpdatedTasks(int page, int size) {
        return taskRepository.findRecentlyUpdatedTasksPaged(size, (long) page * size)
                .onErrorMap(e -> new TaskServiceException("Failed to retrieve recently updated tasks", e));
    }

    // Get task statistics
    public Mono<TaskStats> getTaskStatistics() {
        return Mono.zip(
                taskRepository.countByStatus("PENDING").defaultIfEmpty(0L),
                taskRepository.countByStatus("IN_PROGRESS").defaultIfEmpty(0L),
                taskRepository.countByStatus("COMPLETED").defaultIfEmpty(0L)
        )
        .map(tuple -> new TaskStats(tuple.getT1(), tuple.getT2(), tuple.getT3()))
        .onErrorMap(e -> new TaskServiceException("Failed to retrieve task statistics", e));
    }

    // Private validation methods
    private Mono<Task> validateTask(Task task) {
        if (task == null) {
            return Mono.error(new TaskValidationException("Task cannot be null"));
        }
        
        if (task.getTitle() == null || task.getTitle().trim().isEmpty()) {
            return Mono.error(new TaskValidationException("Task title cannot be empty"));
        }
        
        if (task.getTitle().length() > 255) {
            return Mono.error(new TaskValidationException("Task title cannot exceed 255 characters"));
        }
        
        return validateStatus(task.getStatus())
                .map(validStatus -> {
                    task.setStatus(validStatus);
                    return task;
                });
    }

    private Mono<String> validateStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            return Mono.just("PENDING"); // Default status
        }
        
        String normalizedStatus = status.trim().toUpperCase();
        
        if (!isValidStatus(normalizedStatus)) {
            return Mono.error(new TaskValidationException("Invalid status: " + status + 
                    ". Valid statuses: PENDING, IN_PROGRESS, COMPLETED"));
        }
        
        return Mono.just(normalizedStatus);
    }

    private boolean isValidStatus(String status) {
        return status.equals("PENDING") || 
               status.equals("IN_PROGRESS") || 
               status.equals("COMPLETED");
    }

    // Custom exceptions
    public static class TaskServiceException extends RuntimeException {
        public TaskServiceException(String message) { super(message); }
        public TaskServiceException(String message, Throwable cause) { super(message, cause); }
    }

    public static class TaskNotFoundException extends RuntimeException {
        public TaskNotFoundException(String message) { super(message); }
    }

    public static class TaskValidationException extends RuntimeException {
        public TaskValidationException(String message) { super(message); }
    }

    // Task statistics DTO
    public static class TaskStats {
        private final long pendingCount;
        private final long inProgressCount;
        private final long completedCount;

        public TaskStats(long pendingCount, long inProgressCount, long completedCount) {
            this.pendingCount = pendingCount;
            this.inProgressCount = inProgressCount;
            this.completedCount = completedCount;
        }

        public long getPendingCount() { return pendingCount; }
        public long getInProgressCount() { return inProgressCount; }
        public long getCompletedCount() { return completedCount; }
        public long getTotalCount() { return pendingCount + inProgressCount + completedCount; }
    }
}
