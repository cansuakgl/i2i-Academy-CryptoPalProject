package com.nomisma.demo.trading.web;

import com.nomisma.demo.trading.domain.TradeSide;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Trade history item.")
public record TradeHistoryItemResponse(
	UUID tradeId,
	TradeSide side,
	String assetSymbol,
	String quoteAssetSymbol,
	BigDecimal quantity,
	BigDecimal executionPrice,
	BigDecimal grossAmount,
	Instant executedAt
) {
}
