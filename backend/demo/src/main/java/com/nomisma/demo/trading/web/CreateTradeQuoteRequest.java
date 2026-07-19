package com.nomisma.demo.trading.web;

import com.nomisma.demo.trading.domain.TradeAmountType;
import com.nomisma.demo.trading.domain.TradeSide;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Schema(description = "Request payload for creating a 15-second trade quote.")
public record CreateTradeQuoteRequest(
	@NotBlank
	@Schema(example = "BTC")
	String assetSymbol,
	@NotNull
	@Schema(example = "BUY")
	TradeSide side,
	@NotNull
	@Schema(example = "USD_AMOUNT")
	TradeAmountType amountType,
	@NotNull
	@DecimalMin(value = "0.00000001", inclusive = true)
	@Schema(example = "250")
	BigDecimal amount
) {
}
