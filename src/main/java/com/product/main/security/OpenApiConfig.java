package com.product.main.security;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;

/**
 * OpenAPI 3.0 / Swagger UI configuration.
 * Defines API metadata and configures the JWT bearer security scheme
 * so Swagger UI can send the Authorization header for protected endpoints.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title       = "Products API",
                version     = "v1",
                description = "RESTful API for managing Products and Items with JWT authentication",
                contact     = @Contact(name = "API Support", email = "support@products-api.com")
        ),
        servers = {
                @Server(url = "http://localhost:8080", description = "Local development"),
                @Server(url = "https://api.product-service.com", description = "Production")
        }
)
@SecurityScheme(
        name         = "bearerAuth",
        type         = SecuritySchemeType.HTTP,
        scheme       = "bearer",
        bearerFormat = "JWT",
        in           = SecuritySchemeIn.HEADER
)
public class OpenApiConfig {
	// Configuration handled via annotations above
}
