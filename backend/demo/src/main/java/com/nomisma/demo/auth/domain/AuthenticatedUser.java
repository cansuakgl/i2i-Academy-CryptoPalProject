package com.nomisma.demo.auth.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(description = "Authenticated user details.")
public record AuthenticatedUser(
	@Schema(example = "123e4567-e89b-12d3-a456-426614174000")
	UUID userId,
	@Schema(example = "user@example.com")
	String email,
	@Schema(example = "Satoshi")
	String displayName,
	@Schema(example = "[\"USER\"]")
	List<String> roles
) {
}
