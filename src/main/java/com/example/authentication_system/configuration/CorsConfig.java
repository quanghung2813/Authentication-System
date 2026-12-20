package com.example.authentication_system.configuration;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(CorsProperties.class)
public class CorsConfig {
    private final CorsProperties corsProperties;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // Danh sách origin cụ thể (tuyệt đối không dùng "*")
        config.setAllowedOrigins(corsProperties.allowedOrigins());

        // Cho phép gửi Cookie (refresh_token) và Authorization header
        config.setAllowCredentials(true);

        // Các HTTP method được phép (bắt buộc có OPTIONS cho preflight request)
        config.setAllowedMethods(corsProperties.allowedMethods());

        // Các header client được phép gửi lên
        config.setAllowedHeaders(corsProperties.allowedHeaders());

        // Các header server cho phép trình duyệt đọc (nếu cần)
        if (corsProperties.exposedHeaders() != null) {
            config.setExposedHeaders(corsProperties.exposedHeaders());
        }

        // Cache kết quả preflight OPTIONS trong 1 giờ để giảm tải request thừa
        config.setMaxAge(corsProperties.maxAge().toSeconds());

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
