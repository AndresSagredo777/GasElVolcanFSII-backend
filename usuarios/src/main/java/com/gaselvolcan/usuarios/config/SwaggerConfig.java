package com.gaselvolcan.usuarios.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class SwaggerConfig {

    @Bean
    OpenAPI usuariosOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Gas El Volcan - API de Usuarios")
                .description("Gestión de cuentas, perfiles y roles.")
                .version("1.0.0"));
    }
}
