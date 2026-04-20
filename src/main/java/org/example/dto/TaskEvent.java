package org.example.dto;

import java.time.LocalDateTime;

public class TaskEvent {

    public enum Type {
        CREATED,
        UPDATED,
        DELETED,
        STATUS_CHANGED
    }

    private Type type;
    private Long taskId;
    private TaskResponse task;
    private LocalDateTime timestamp;

    public TaskEvent() {}

    public TaskEvent(Type type, Long taskId, TaskResponse task) {
        this.type = type;
        this.taskId = taskId;
        this.task = task;
        this.timestamp = LocalDateTime.now();
    }

    public static TaskEvent created(TaskResponse task) {
        return new TaskEvent(Type.CREATED, task.getId(), task);
    }

    public static TaskEvent updated(TaskResponse task) {
        return new TaskEvent(Type.UPDATED, task.getId(), task);
    }

    public static TaskEvent deleted(Long taskId) {
        return new TaskEvent(Type.DELETED, taskId, null);
    }

    public static TaskEvent statusChanged(TaskResponse task) {
        return new TaskEvent(Type.STATUS_CHANGED, task.getId(), task);
    }

    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public TaskResponse getTask() { return task; }
    public void setTask(TaskResponse task) { this.task = task; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
