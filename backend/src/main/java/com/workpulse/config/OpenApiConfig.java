package com.workpulse.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI workPulseOpenAPI() {

        return new OpenAPI()

                .info(
                        new Info()
                                .title("WorkPulse API")
                                .description("""
                                        WorkPulse is a Workforce Intelligence Platform.

                                        This API provides endpoints for organization,
                                        employee, attendance and performance management.
                                        """)
                                .version("1.0.0")
                                .contact(
                                        new Contact()
                                                .name("Umut Tekin")
                                                .email("umut@example.com")
                                )
                                .license(
                                        new License()
                                                .name("Apache 2.0")
                                )
                )

                .externalDocs(
                        new ExternalDocumentation()
                                .description("WorkPulse Documentation")
                );

    }

}