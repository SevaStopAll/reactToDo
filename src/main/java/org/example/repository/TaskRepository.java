package org.example.repository;

import org.example.model.Task;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface TaskRepository extends ReactiveCrudRepository<Task, Long> {

    // Find all tasks with pagination
    @Query("SELECT * FROM to_do.tasks ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<Task> findAllPaged(int limit, long offset);

    // Find tasks by status
    Flux<Task> findByStatus(String status);

    // Find tasks by status with pagination
    @Query("SELECT * FROM to_do.tasks WHERE status = :status ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<Task> findByStatusPaged(String status, int limit, long offset);

    // Find tasks by title containing text (case insensitive)
    @Query("SELECT * FROM to_do.tasks WHERE LOWER(title) LIKE LOWER(CONCAT('%', :title, '%'))")
    Flux<Task> findByTitleContainingIgnoreCase(String title);

    // Find tasks by status and created after date
    @Query("SELECT * FROM to_do.tasks WHERE status = :status AND created_at > :date")
    Flux<Task> findByStatusAndCreatedAtAfter(String status, java.time.LocalDateTime date);

    // Count tasks by status
    @Query("SELECT COUNT(*) FROM to_do.tasks WHERE status = :status")
    Mono<Long> countByStatus(String status);

    // Find pending tasks ordered by creation date
    @Query("SELECT * FROM to_do.tasks WHERE status = 'PENDING' ORDER BY created_at ASC")
    Flux<Task> findPendingTasksOrderByCreatedAt();

    // Find pending tasks with pagination
    @Query("SELECT * FROM to_do.tasks WHERE status = 'PENDING' ORDER BY created_at ASC LIMIT :limit OFFSET :offset")
    Flux<Task> findPendingTasksPaged(int limit, long offset);

    // Find recently updated tasks (last 24 hours)
    @Query("SELECT * FROM to_do.tasks WHERE updated_at >= NOW() - INTERVAL '24 hours' ORDER BY updated_at DESC")
    Flux<Task> findRecentlyUpdatedTasks();

    // Find recently updated tasks with pagination
    @Query("SELECT * FROM to_do.tasks WHERE updated_at >= NOW() - INTERVAL '24 hours' ORDER BY updated_at DESC LIMIT :limit OFFSET :offset")
    Flux<Task> findRecentlyUpdatedTasksPaged(int limit, long offset);

    // Search tasks by title or description
    @Query("SELECT * FROM to_do.tasks WHERE LOWER(title) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(description) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Flux<Task> searchTasks(String searchTerm);

    // Search tasks with pagination
    @Query("SELECT * FROM to_do.tasks WHERE LOWER(title) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(description) LIKE LOWER(CONCAT('%', :searchTerm, '%')) ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<Task> searchTasksPaged(String searchTerm, int limit, long offset);

    // Update task status by ID
    @Query("UPDATE to_do.tasks SET status = :status, updated_at = CURRENT_TIMESTAMP WHERE id = :id")
    Mono<Integer> updateTaskStatus(Long id, String status);
}
