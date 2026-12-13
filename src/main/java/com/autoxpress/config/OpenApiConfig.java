package com.autoxpress.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Gives the Swagger page a title and description.
// Swagger works without this class; it only fills in the header.
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI autoXpressOpenApi() {
        Info info = new Info()
                .title("AutoXpress Business Management API")
                .version("1.0")
                .description("Customers, suppliers, products, imports.html, inventory, "
                        + "sales, payments.js, tire clinic and reports.");
        return new OpenAPI().info(info);
    }
}