package com.nomisma.demo.auth.web;

import com.nomisma.demo.auth.domain.AuthenticatedUser;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "Response returned after a successful login.")
public record LoginResponse(
	AuthenticatedUser user,
	@Schema(example = "2026-07-24T12:00:00Z")
	Instant sessionExpiresAt
) {
}
