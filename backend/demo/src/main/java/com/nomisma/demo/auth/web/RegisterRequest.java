package com.nomisma.demo.auth.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Payload for creating a new user account.")
public record RegisterRequest(
	@Schema(example = "user@example.com")
	@NotBlank
	@Email
	String email,
	@Schema(example = "correct horse battery staple")
	@NotBlank
	@Size(min = 8, max = 72)
	String password,
	@Schema(example = "Satoshi")
	@NotBlank
	@Size(max = 100)
	String displayName
) {
}
