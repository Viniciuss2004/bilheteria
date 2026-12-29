package com.viniciusandrade.bilheteria.comum;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

/** Adiciona o botão "Authorize" no Swagger UI, para testar as rotas protegidas com o token do login. */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Bilheteria API", version = "v1",
                description = "Venda de ingressos para eventos. Faça login em /api/auth/login e use o token no Authorize."),
        security = @SecurityRequirement(name = "bearer"))
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
