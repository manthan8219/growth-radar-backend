package com.growthradar.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfiguration {

    /**
     * Expose Clock as a bean so all services use the same clock.
     * Tests can override this bean with a fixed clock for deterministic assertions.
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
