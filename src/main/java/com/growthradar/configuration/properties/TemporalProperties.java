package com.growthradar.configuration.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Temporal SDK configuration properties.
 * Bound from the "temporal" prefix in application.yml.
 */
@ConfigurationProperties(prefix = "temporal")
public record TemporalProperties(
        Connection connection,
        String namespace,
        boolean enabled
) {
    public record Connection(String target) {}

    public String target() {
        return connection != null ? connection.target() : "localhost:7233";
    }
}
