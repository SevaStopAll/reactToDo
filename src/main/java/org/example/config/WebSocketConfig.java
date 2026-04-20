package org.example.config;

import org.example.websocket.TaskWebSocketHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.reactive.HandlerMapping;
import org.springframework.web.reactive.handler.SimpleUrlHandlerMapping;
import org.springframework.web.reactive.socket.server.support.WebSocketHandlerAdapter;

import java.util.Map;

/**
 * Registers reactive WebSocket endpoints.
 * <p>
 * Endpoint: {@code ws://<host>/ws/tasks} — streams {@link org.example.dto.TaskEvent}
 * objects serialized to JSON to every connected client.
 */
@Configuration
public class WebSocketConfig {

    private static final String TASKS_WS_PATH = "/ws/tasks";

    @Bean
    public HandlerMapping webSocketHandlerMapping(TaskWebSocketHandler taskWebSocketHandler) {
        SimpleUrlHandlerMapping mapping = new SimpleUrlHandlerMapping();
        mapping.setUrlMap(Map.of(TASKS_WS_PATH, taskWebSocketHandler));
        mapping.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return mapping;
    }

    @Bean
    public WebSocketHandlerAdapter webSocketHandlerAdapter() {
        return new WebSocketHandlerAdapter();
    }
}
