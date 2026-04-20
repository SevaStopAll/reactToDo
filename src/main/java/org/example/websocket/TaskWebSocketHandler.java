package org.example.websocket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.TaskEvent;
import org.example.service.TaskEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketSession;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Reactive WebSocket handler that streams {@link TaskEvent}s as JSON to every
 * connected client. Built on top of WebFlux (non-blocking).
 */
@Slf4j
@Component
public class TaskWebSocketHandler implements WebSocketHandler {

    private final TaskEventPublisher publisher;
    private final ObjectMapper objectMapper;

    public TaskWebSocketHandler(TaskEventPublisher publisher, ObjectMapper objectMapper) {
        this.publisher = publisher;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        log.info("WebSocket client connected: {}", session.getId());

        Flux<String> outbound = publisher.events()
                .map(this::toJson)
                .filter(json -> !json.isEmpty())
                .doOnCancel(() -> log.info("WebSocket client disconnected: {}", session.getId()))
                .doOnError(e -> log.error("WebSocket stream error for session {}", session.getId(), e));

        Mono<Void> send = session.send(outbound.map(session::textMessage));

        // Drain incoming messages (we don't process them) so session stays alive
        Mono<Void> receive = session.receive().then();

        return Mono.zip(send, receive).then();
    }

    private String toJson(TaskEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize TaskEvent", e);
            return "";
        }
    }
}
