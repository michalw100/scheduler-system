package com.scheduler.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI schedulerOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Scheduler API")
                .version("v1")
                .description("Home Assessment Scheduling System REST API"));
    }
}
