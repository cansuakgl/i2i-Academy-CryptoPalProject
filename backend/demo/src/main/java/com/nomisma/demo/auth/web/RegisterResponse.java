package com.nomisma.demo.auth.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Response returned after a successful registration.")
public record RegisterResponse(
	@Schema(example = "123e4567-e89b-12d3-a456-426614174000")
	UUID userId,
	@Schema(example = "user@example.com")
	String email,
	@Schema(example = "Satoshi")
	String displayName,
	@Schema(example = "2750.34")
	BigDecimal startingBalance,
	@Schema(example = "USD")
	String balanceAssetSymbol
) {
}
