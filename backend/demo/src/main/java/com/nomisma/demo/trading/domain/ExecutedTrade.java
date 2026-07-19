package com.nomisma.demo.trading.domain;

import java.time.Instant;
import java.util.UUID;

public record ExecutedTrade(
	UUID tradeId,
	TradeQuote quote,
	Instant executedAt
) {
}
