package com.growthradar.configuration.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Application-level configuration properties.
 * Bound from the "app" prefix in application.yml.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String name,
        String version,
        Cors cors,
        Pagination pagination,
        Jwt jwt,
        Discovery discovery,
        Ai ai
) {
    public record Cors(String allowedOrigins) {}
    public record Pagination(int defaultSize, int maxSize) {}
    public record Jwt(String secret, long expirationMs) {}
    public record Discovery(GooglePlaces googlePlaces, Csv csv, Async async) {
        public record GooglePlaces(String apiKey, String baseUrl) {}
        public record Csv(String basePath) {}
        public record Async(int corePoolSize, int maxPoolSize, int queueCapacity) {}
    }
    public record Ai(
            String provider,
            String openAiApiKey,
            String anthropicApiKey,
            String ollamaBaseUrl,
            String ollamaModel
    ) {}
}
