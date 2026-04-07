package com.canteengo.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Bean
    public OpenAPI canteenGoOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("CanteenGo API")
                        .description("Multi-tenant canteen management and food ordering platform REST API")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("CanteenGo Team")
                                .email("support@canteengo.com"))
                        .license(new License()
                                .name("Proprietary")
                                .url("https://canteengo.com/license")))
                .servers(List.of(
                        new Server().url(baseUrl).description("Local server"),
                        new Server().url("https://api.canteengo.com").description("Production"),
                        new Server().url("https://staging-api.canteengo.com").description("Staging")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Enter your JWT access token")));
    }
}
