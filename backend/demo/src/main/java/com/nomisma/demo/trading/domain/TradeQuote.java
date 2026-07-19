package com.nomisma.demo.trading.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TradeQuote(
	UUID quoteId,
	UUID userId,
	TradeSide side,
	TradeAmountType amountType,
	String assetSymbol,
	String quoteAssetSymbol,
	BigDecimal requestedAmount,
	BigDecimal assetQuantity,
	BigDecimal quoteAmount,
	BigDecimal executionPrice,
	Instant createdAt,
	Instant expiresAt
) {
}
