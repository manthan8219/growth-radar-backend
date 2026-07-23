package com.growthradar.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfiguration {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("GrowthRadar API")
                        .description("""
                                GrowthRadar — Intelligent Business Opportunity Discovery Platform.

                                This API orchestrates campaign-driven discovery of local businesses,
                                website analysis, opportunity scoring, and outreach pipelines.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("GrowthRadar Engineering")
                                .email("engineering@growthradar.ai"))
                        .license(new License().name("Proprietary")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local"),
                        new Server().url("https://api.growthradar.ai").description("Production")
                ));
    }
}
