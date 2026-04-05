package com.example.demo.config;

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
    public OpenAPI portalOpenApi(PlatformProperties properties) {
        return new OpenAPI()
                .info(new Info()
                        .title("PKI / KMS Portal API")
                        .description("Interactive API documentation for the demo PKI, KMS, CLM, approvals, and reporting portal.")
                        .version(properties.revision())
                        .contact(new Contact().name(properties.customer()))
                        .license(new License().name("Internal Demo Use")))
                .externalDocs(new ExternalDocumentation()
                        .description("Implementation gaps")
                        .url("/ui/implementation-gaps"));
    }
}
