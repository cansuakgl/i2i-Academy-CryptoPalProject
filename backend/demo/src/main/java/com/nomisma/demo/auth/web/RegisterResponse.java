package com.nomisma.demo.auth.web;

import com.nomisma.demo.auth.domain.AuthenticatedUser;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Response returned after a successful registration.")
public record RegisterResponse(
	@Schema(example = "123e4567-e89b-12d3-a456-426614174000")
	UUID userId,
	@Schema(example = "user@example.com")
	String email,
	@Schema(example = "Satoshi")
	String displayName,
	AuthenticatedUser user,
	@Schema(example = "2026-07-24T12:00:00Z")
	Instant sessionExpiresAt,
	@Schema(example = "2750.34")
	BigDecimal startingBalance,
	@Schema(example = "USD")
	String balanceAssetSymbol
) {
}
