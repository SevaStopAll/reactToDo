package org.example.service;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.TaskEvent;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/**
 * Bridge between service layer and WebSocket subscribers.
 * Uses a multicast sink so every connected client receives each published event.
 */
@Slf4j
@Component
public class TaskEventPublisher {

    private final Sinks.Many<TaskEvent> sink = Sinks.many().multicast().onBackpressureBuffer();

    public void publish(TaskEvent event) {
        Sinks.EmitResult result = sink.tryEmitNext(event);
        if (result.isFailure()) {
            log.warn("Failed to emit task event {}: {}", event.getType(), result);
        }
    }

    public Flux<TaskEvent> events() {
        return sink.asFlux();
    }
}
