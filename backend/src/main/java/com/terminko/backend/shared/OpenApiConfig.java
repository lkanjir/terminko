package com.terminko.backend.shared;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI terminkoOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Terminko API")
                        .version("v1")
                        .description("Backend API for doctors, calls, scheduling, availability, and appointments.")
                        .license(new License().name("Internal")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Local backend")
                ));
    }
}
