package com.library.muras.catalog.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Muras Digital Library API")
                        .version("1.0.0")
                        .description(
                                "REST API for the Muras Digital Library. " +
                                        "Provides endpoints for materials, translations, " +
                                        "authors, categories and catalog management."
                        ));
    }
}