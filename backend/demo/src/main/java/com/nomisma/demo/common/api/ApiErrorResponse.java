package com.nomisma.demo.common.api;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Standard API error response.")
public record ApiErrorResponse(
	@Schema(example = "UNAUTHORIZED")
	String code,
	@Schema(example = "Authentication is required to access this resource.")
	String message
) {
}
