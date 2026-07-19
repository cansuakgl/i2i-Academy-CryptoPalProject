package com.nomisma.demo.portfolio.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Portfolio wallet balance details.")
public record PortfolioWalletResponse(
	String assetSymbol,
	String assetName,
	String assetType,
	BigDecimal availableBalance,
	BigDecimal lockedBalance,
	BigDecimal totalBalance,
	BigDecimal priceUsd,
	BigDecimal estimatedValueUsd
) {
}
