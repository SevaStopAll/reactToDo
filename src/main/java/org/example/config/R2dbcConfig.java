package org.example.config;

import io.r2dbc.spi.ConnectionFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.data.r2dbc.convert.R2dbcCustomConversions;
import org.springframework.data.r2dbc.dialect.PostgresDialect;
import org.springframework.data.r2dbc.dialect.R2dbcDialect;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;

import java.util.List;

@Slf4j
@Configuration
@EnableR2dbcRepositories(basePackages = "org.example.repository")
public class R2dbcConfig {

    
    public R2dbcDialect r2dbcDialect() {
        return PostgresDialect.INSTANCE;
    }

    @Bean
    public R2dbcCustomConversions r2dbcCustomConversions() {
        List<Converter<?, ?>> converters = List.of(
            // Add custom converters if needed
            // Example: String to LocalDateTime converter
            // new StringToLocalDateTimeConverter()
        );
        
        log.info("Registering R2DBC custom conversions: {} converters", converters.size());
        return R2dbcCustomConversions.of(r2dbcDialect(), converters.toArray(new Converter[0]));
    }

    // Example of a custom converter (commented out for now)
    /*
    @Bean
    public Converter<String, LocalDateTime> stringToLocalDateTimeConverter() {
        return new StringToLocalDateTimeConverter();
    }
    
    public static class StringToLocalDateTimeConverter implements Converter<String, LocalDateTime> {
        @Override
        public LocalDateTime convert(String source) {
            return LocalDateTime.parse(source);
        }
    }
    */
}
