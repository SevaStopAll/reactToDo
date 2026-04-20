package org.example.controller;

import org.example.dto.CreateTaskRequest;
import org.example.dto.ErrorResponse;
import org.example.dto.TaskResponse;
import org.example.dto.UpdateStatusRequest;
import org.example.dto.UpdateTaskRequest;
import org.example.model.Task;
import org.example.service.TaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // GET /tasks - Get all tasks with pagination and filtering
    @GetMapping
    public Flux<TaskResponse> getAllTasks(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search) {
        
        log.info("Getting tasks - page: {}, size: {}, status: {}, search: {}", page, size, status, search);

        final Flux<Task> tasksFlux;
        if (search != null && !search.trim().isEmpty()) {
            tasksFlux = taskService.searchTasks(search.trim(), page, size);
        } else if (status != null && !status.trim().isEmpty()) {
            tasksFlux = taskService.getTasksByStatus(status.trim(), page, size);
        } else {
            tasksFlux = taskService.getAllTasks(page, size);
        }

        return tasksFlux
                .map(TaskResponse::fromEntity)
                .doOnComplete(() -> log.info("Successfully retrieved tasks"));
    }

    // GET /tasks/{id} - Get task by ID
    @GetMapping("/{id}")
    public Mono<ResponseEntity<TaskResponse>> getTaskById(@PathVariable Long id) {
        log.info("Getting task by id: {}", id);
        
        return taskService.getTaskById(id)
                .map(TaskResponse::fromEntity)
                .map(ResponseEntity::ok)
                .doOnNext(response ->
                    log.info("Successfully retrieved task with id: {}", id))
                .doOnError(e -> log.error("Error getting task with id: {}", id, e));
    }

    // POST /tasks - Create new task
    @PostMapping
    public Mono<ResponseEntity<TaskResponse>> createTask(@Valid @RequestBody CreateTaskRequest request) {
        log.info("Creating new task: {}", request.getTitle());
        
        return taskService.createTask(request.toEntity())
                .map(TaskResponse::fromEntity)
                .map(createdTask -> ResponseEntity.status(HttpStatus.CREATED).body(createdTask))
                .doOnNext(response ->
                    log.info("Successfully created task with id: {}",
                            response.getBody().getId()))
                .doOnError(e -> log.error("Error creating task", e));
    }

    // PUT /tasks/{id} - Update existing task
    @PutMapping("/{id}")
    public Mono<ResponseEntity<TaskResponse>> updateTask(
            @PathVariable Long id, 
            @Valid @RequestBody UpdateTaskRequest request) {
        log.info("Updating task with id: {}", id);
        
        return taskService.updateTask(id, request.toEntity())
                .map(TaskResponse::fromEntity)
                .map(ResponseEntity::ok)
                .doOnNext(response ->
                    log.info("Successfully updated task with id: {}", id))
                .doOnError(e -> log.error("Error updating task with id: {}", id, e));
    }

    // DELETE /tasks/{id} - Delete task
    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> deleteTask(@PathVariable Long id) {
        log.info("Deleting task with id: {}", id);
        
        return taskService.deleteTask(id)
                .then(Mono.<ResponseEntity<Void>>just(ResponseEntity.noContent().build()))
                .doOnNext(response ->
                    log.info("Successfully deleted task with id: {}", id))
                .doOnError(e -> log.error("Error deleting task with id: {}", id, e));
    }

    // PATCH /tasks/{id}/status - Update task status
    @PatchMapping("/{id}/status")
    public Mono<ResponseEntity<TaskResponse>> updateTaskStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request) {
        log.info("Updating status for task with id: {} to {}", id, request.getStatus());
        
        return taskService.updateTaskStatus(id, request.getStatus())
                .map(TaskResponse::fromEntity)
                .map(ResponseEntity::ok)
                .doOnNext(response ->
                    log.info("Successfully updated status for task with id: {}", id))
                .doOnError(e -> log.error("Error updating status for task with id: {}", id, e));
    }

    // GET /tasks/pending - Get pending tasks
    @GetMapping("/pending")
    public Flux<TaskResponse> getPendingTasks(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) int size) {
        
        log.info("Getting pending tasks - page: {}, size: {}", page, size);
        
        return taskService.getPendingTasks(page, size)
                .map(TaskResponse::fromEntity)
                .doOnComplete(() -> log.info("Successfully retrieved pending tasks"));
    }

    // GET /tasks/recent - Get recently updated tasks
    @GetMapping("/recent")
    public Flux<TaskResponse> getRecentlyUpdatedTasks(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) int size) {
        
        log.info("Getting recently updated tasks - page: {}, size: {}", page, size);
        
        return taskService.getRecentlyUpdatedTasks(page, size)
                .map(TaskResponse::fromEntity)
                .doOnComplete(() -> log.info("Successfully retrieved recently updated tasks"));
    }

    // GET /tasks/stats - Get task statistics
    @GetMapping("/stats")
    public Mono<TaskService.TaskStats> getTaskStatistics() {
        log.info("Getting task statistics");
        
        return taskService.getTaskStatistics()
                .doOnSuccess(stats -> log.info("Successfully retrieved task statistics"))
                .doOnError(e -> log.error("Error getting task statistics", e));
    }

    // Exception handler for not found errors
    @ExceptionHandler(TaskService.TaskNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFoundException(TaskService.TaskNotFoundException e) {
        log.warn("Task not found: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("NOT_FOUND", e.getMessage()));
    }

    // Exception handler for validation errors
    @ExceptionHandler(TaskService.TaskValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(TaskService.TaskValidationException e) {
        log.warn("Validation error: {}", e.getMessage());
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("VALIDATION_ERROR", e.getMessage()));
    }

    // Exception handler for service errors
    @ExceptionHandler(TaskService.TaskServiceException.class)
    public ResponseEntity<ErrorResponse> handleServiceException(TaskService.TaskServiceException e) {
        log.error("Service error: {}", e.getMessage(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("SERVICE_ERROR", "Internal server error"));
    }

    // Fallback exception handler for unexpected errors
    @ExceptionHandler(Throwable.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(Throwable e) {
        log.error("Unexpected error: {}", e.getMessage(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("INTERNAL_ERROR", "An unexpected error occurred"));
    }

}
