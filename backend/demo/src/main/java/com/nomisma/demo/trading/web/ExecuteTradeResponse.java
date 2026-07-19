package com.nomisma.demo.trading.web;

import com.nomisma.demo.trading.domain.TradeAmountType;
import com.nomisma.demo.trading.domain.TradeSide;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Result of a successfully executed trade.")
public record ExecuteTradeResponse(
	UUID tradeId,
	UUID quoteId,
	TradeSide side,
	String assetSymbol,
	String quoteAssetSymbol,
	TradeAmountType amountType,
	BigDecimal requestedAmount,
	BigDecimal assetQuantity,
	BigDecimal quoteAmount,
	BigDecimal executionPrice,
	Instant executedAt
) {
}
