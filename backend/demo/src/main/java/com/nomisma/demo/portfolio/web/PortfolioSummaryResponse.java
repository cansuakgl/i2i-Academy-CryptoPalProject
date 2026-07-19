package com.nomisma.demo.portfolio.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Portfolio summary values for the authenticated user.")
public record PortfolioSummaryResponse(
	BigDecimal availableUsdBalance,
	BigDecimal totalEstimatedValueUsd,
	int walletCount
) {
}
