package com.nomisma.demo.portfolio.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.nomisma.demo.assets.UsdAssetPricingService;
import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.trading.domain.WalletSnapshot;
import com.nomisma.demo.trading.infrastructure.TradingRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceTests {

	@Mock
	private TradingRepository tradingRepository;

	@Mock
	private UsdAssetPricingService usdAssetPricingService;

	private PortfolioService portfolioService;

	private AuthenticatedUser authenticatedUser;

	@BeforeEach
	void setUp() {
		portfolioService = new PortfolioService(tradingRepository, usdAssetPricingService);
		authenticatedUser = new AuthenticatedUser(UUID.randomUUID(), "user@example.com", "Satoshi", List.of("USER"));
	}

	@Test
	void summaryAggregatesWalletUsdValues() {
		when(tradingRepository.findWalletsByUserId(authenticatedUser.userId())).thenReturn(
			List.of(
				new WalletSnapshot(UUID.randomUUID(), "USD", "US Dollar", "FIAT", 2, new BigDecimal("500"), BigDecimal.ZERO),
				new WalletSnapshot(UUID.randomUUID(), "BTC", "Bitcoin", "CRYPTO", 8, new BigDecimal("0.01"), BigDecimal.ZERO)
			)
		);
		when(usdAssetPricingService.findPriceUsd("USD")).thenReturn(Optional.of(BigDecimal.ONE));
		when(usdAssetPricingService.findPriceUsd("BTC")).thenReturn(Optional.of(new BigDecimal("100000")));

		var summary = portfolioService.getSummary(authenticatedUser);

		assertThat(summary.availableUsdBalance()).isEqualByComparingTo("500");
		assertThat(summary.totalEstimatedValueUsd()).isEqualByComparingTo("1500");
		assertThat(summary.walletCount()).isEqualTo(2);
	}
}
