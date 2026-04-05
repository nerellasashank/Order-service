package com.cognizant.ecom.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SwaggerConfig — OpenAPI 3 Documentation
 * Visit: http://localhost:8082/swagger-ui.html
 * Click "Authorize" and paste Bearer token to test protected APIs.
 */
@Configuration
public class SwaggerConfig {

    private static final String SECURITY_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI orderServiceOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Order Service API")
                .description(
                    "Microservice for Cart, Order, and Shipment management.\n\n" +
                    "**Auth:** Get JWT from Identity Service → Click Authorize → " +
                    "Enter: `Bearer <token>`\n\n" +
                    "**Port:** 8082 | **DB:** order_db"
                )
                .version("1.0.0")
                .contact(new Contact()
                    .name("Team 2 — Order Service")
                    .email("team2@cognizant.com")))
            .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME))
            .components(new Components()
                .addSecuritySchemes(SECURITY_SCHEME,
                    new SecurityScheme()
                        .name(SECURITY_SCHEME)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
