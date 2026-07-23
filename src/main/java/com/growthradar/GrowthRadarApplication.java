package com.growthradar;

import com.growthradar.configuration.properties.AppProperties;
import com.growthradar.configuration.properties.TemporalProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({AppProperties.class, TemporalProperties.class})
public class GrowthRadarApplication {

    public static void main(String[] args) {
        SpringApplication.run(GrowthRadarApplication.class, args);
    }
}
