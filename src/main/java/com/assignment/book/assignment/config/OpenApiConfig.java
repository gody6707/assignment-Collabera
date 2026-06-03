package com.assignment.book.assignment.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI customOpenApi(
			@Value("${app.openapi.title:Book Library System API}") String title,
			@Value("${app.openapi.description:REST API for registering borrowers, registering books, borrowing books, and returning books.}") String description,
			@Value("${app.openapi.version:v1}") String version) {
		return new OpenAPI()
				.components(new Components()
						.addSecuritySchemes("basicAuth", new SecurityScheme()
								.type(SecurityScheme.Type.HTTP)
								.scheme("basic")))
				.addSecurityItem(new SecurityRequirement().addList("basicAuth"))
				.info(new Info()
						.title(title)
						.description(description)
						.version(version));
	}
}
