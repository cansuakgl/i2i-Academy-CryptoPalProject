package com.nomisma.demo.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

	@Bean
	public OpenAPI nomismaOpenApi() {
		return new OpenAPI().info(
			new Info()
				.title("Nomisma API")
				.version("v1")
				.description("Authentication, user onboarding, and cache-backed API endpoints for Nomisma.")
		);
	}
}
