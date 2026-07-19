package com.nomisma.demo.trading.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

@Schema(description = "Request payload for executing a previously-issued trade quote.")
public record ExecuteTradeRequest(
	@NotNull
	@Schema(example = "123e4567-e89b-12d3-a456-426614174000")
	UUID quoteId
) {
}
