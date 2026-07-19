package com.nomisma.demo.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@SecurityScheme(
	name = "sessionCookieAuth",
	type = SecuritySchemeType.APIKEY,
	in = SecuritySchemeIn.COOKIE,
	paramName = "nomisma_session"
)
public class OpenApiConfiguration {

	@Bean
	public OpenAPI nomismaOpenApi() {
		return new OpenAPI().info(
			new Info()
				.title("Nomisma")
				.version("v1")
				.description("Authentication, market data, trading, portfolio, and AI chat endpoints for Nomisma.")
				.contact(new Contact().name("Nomisma"))
		);
	}
}
