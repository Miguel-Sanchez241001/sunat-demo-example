package com.demo.sunat.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI sunatConsultaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sunat-Consulta API")
                        .version("v1")
                        .description("Microservicio para consulta de RUC usando Decolecta + OpenFeign")
                        .license(new License().name("Uso academico")));
    }
}
