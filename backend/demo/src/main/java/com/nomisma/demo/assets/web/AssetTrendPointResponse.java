package com.nomisma.demo.assets.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;

@Schema(description = "Historical USD price point for an asset.")
public record AssetTrendPointResponse(
	String assetSymbol,
	BigDecimal priceUsd,
	Instant recordedAt,
	String source
) {
}
