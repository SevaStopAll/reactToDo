package org.example.config;

import io.r2dbc.spi.ConnectionFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.r2dbc.connection.init.ConnectionFactoryInitializer;
import org.springframework.r2dbc.connection.init.ResourceDatabasePopulator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Slf4j
@Configuration
public class DatabaseConfig {

    @Bean
    public ConnectionFactoryInitializer initializer(ConnectionFactory connectionFactory) {
        ConnectionFactoryInitializer initializer = new ConnectionFactoryInitializer();
        initializer.setConnectionFactory(connectionFactory);
        
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
            new ClassPathResource("schema.sql")
        );
        populator.setContinueOnError(true);
        
        initializer.setDatabasePopulator(populator);
        
        return initializer;
    }

    @Bean
    public CommandLineRunner testDatabaseConnection(ConnectionFactory connectionFactory) {
        return args -> {
            log.info("Testing database connection...");
            
            Mono.from(connectionFactory.create())
                .flatMap(connection -> 
                    Flux.from(connection.createStatement("SELECT 1 as test")
                        .execute())
                        .flatMap(result -> result.map((row, metadata) -> 
                            row.get("test", Integer.class)))
                        .next()
                        .doFinally(signalType -> connection.close())
                )
                .doOnSuccess(result -> log.info("Database connection successful! Result: {}", result))
                .doOnError(error -> log.error("Database connection failed!", error))
                .block();
        };
    }
}
