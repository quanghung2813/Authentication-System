package com.example.authentication_system.configuration;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(
        @NotEmpty(message = "CORS allowed-origins must not be empty")
        List<String> allowedOrigins,
        @NotEmpty
        List<String> allowedMethods,
        @NotEmpty
        List<String> allowedHeaders,
        List<String> exposedHeaders,
        @NotNull
        Duration maxAge
) {
    public CorsProperties {
        if (allowedOrigins != null && allowedOrigins.contains("*")) {
            throw new IllegalArgumentException(
                    "CORS allowed-origins must not contain '*' when allowCredentials is true"
            );
        }
    }
}
