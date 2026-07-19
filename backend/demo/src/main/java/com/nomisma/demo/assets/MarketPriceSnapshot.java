package com.nomisma.demo.assets;

import java.math.BigDecimal;
import java.time.Instant;

public record MarketPriceSnapshot(
	String symbol,
	String externalId,
	BigDecimal priceUsd,
	Instant lastUpdatedAt
) {
}
