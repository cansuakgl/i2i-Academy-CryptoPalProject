package com.nomisma.demo.trading.web;

import com.nomisma.demo.trading.domain.TradeAmountType;
import com.nomisma.demo.trading.domain.TradeSide;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "A price-locked trade quote.")
public record CreateTradeQuoteResponse(
	UUID quoteId,
	TradeSide side,
	String assetSymbol,
	String quoteAssetSymbol,
	TradeAmountType amountType,
	BigDecimal requestedAmount,
	BigDecimal assetQuantity,
	BigDecimal quoteAmount,
	BigDecimal executionPrice,
	Instant createdAt,
	Instant expiresAt
) {
}
