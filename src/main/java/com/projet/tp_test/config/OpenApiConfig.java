package com.projet.tp_test.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "API REST Sécurisée - Produits et Utilisateurs",
                version = "1.0.0",
                description = "API REST Spring Boot sécurisée par JWT (HS256) et rôles USER / ADMIN, avec persistance PostgreSQL."
        )
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Collez uniquement le jeton JWT (sans le préfixe Bearer ni guillemets)."
)
public class OpenApiConfig {
}
