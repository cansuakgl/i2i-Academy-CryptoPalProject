package com.nomisma.demo.assets.domain;

import java.math.BigDecimal;
import java.time.Instant;

public record AssetPriceTrendPoint(
	String assetSymbol,
	BigDecimal priceUsd,
	Instant recordedAt,
	String source
) {
}
