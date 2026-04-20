package org.example.controller;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.TaskEvent;
import org.example.service.TaskEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Server-Sent Events endpoints for real-time task updates.
 * <p>
 * Unlike WebSocket, SSE is a one-way stream over plain HTTP, works through
 * most proxies and load balancers without special configuration, and is
 * trivially consumable from browsers via {@code EventSource}.
 */
@Slf4j
@RestController
@RequestMapping("/api/tasks")
public class TaskStreamController {

    private static final Duration HEARTBEAT_INTERVAL = Duration.ofSeconds(15);

    private final TaskEventPublisher eventPublisher;

    public TaskStreamController(TaskEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    /**
     * Streams task change events as Server-Sent Events.
     * <p>
     * Optional {@code type} query parameter filters events by their type, e.g.
     * {@code /api/tasks/stream?type=CREATED,UPDATED}. When omitted, all event
     * types are streamed.
     * <p>
     * A heartbeat comment event is emitted every {@link #HEARTBEAT_INTERVAL}
     * to keep the connection alive through idle-timeout proxies.
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<TaskEvent>> streamTasks(
            @RequestParam(value = "type", required = false) String typeFilter) {

        Set<TaskEvent.Type> allowedTypes = parseTypeFilter(typeFilter);
        log.info("SSE client subscribed, filter: {}", allowedTypes);

        Flux<ServerSentEvent<TaskEvent>> events = eventPublisher.events()
                .filter(event -> allowedTypes.contains(event.getType()))
                .map(event -> ServerSentEvent.<TaskEvent>builder()
                        .id(String.valueOf(event.getTaskId()))
                        .event(event.getType().name())
                        .data(event)
                        .build());

        // Heartbeat keeps the connection open through proxies with idle timeouts.
        Flux<ServerSentEvent<TaskEvent>> heartbeat = Flux.interval(HEARTBEAT_INTERVAL)
                .map(tick -> ServerSentEvent.<TaskEvent>builder()
                        .comment("keep-alive")
                        .build());

        return Flux.merge(events, heartbeat)
                .doOnCancel(() -> log.info("SSE client unsubscribed"))
                .doOnError(e -> log.error("SSE stream error", e));
    }

    private Set<TaskEvent.Type> parseTypeFilter(String typeFilter) {
        if (typeFilter == null || typeFilter.isBlank()) {
            return EnumSet.allOf(TaskEvent.Type.class);
        }
        return java.util.Arrays.stream(typeFilter.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(String::toUpperCase)
                .map(s -> {
                    try {
                        return TaskEvent.Type.valueOf(s);
                    } catch (IllegalArgumentException e) {
                        log.warn("Unknown TaskEvent.Type in filter: {}", s);
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(TaskEvent.Type.class)));
    }
}
