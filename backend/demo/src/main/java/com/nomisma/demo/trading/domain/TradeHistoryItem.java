package com.nomisma.demo.trading.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TradeHistoryItem(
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
