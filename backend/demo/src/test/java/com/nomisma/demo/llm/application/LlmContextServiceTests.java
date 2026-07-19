package com.nomisma.demo.llm.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nomisma.demo.assets.RedisAssetCacheService;
import com.nomisma.demo.assets.domain.AssetPriceTrendPoint;
import com.nomisma.demo.assets.infrastructure.AssetPriceHistoryRepository;
import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.auth.domain.UserAccount;
import com.nomisma.demo.auth.infrastructure.UserAccountRepository;
import com.nomisma.demo.llm.LlmProperties;
import com.nomisma.demo.portfolio.application.PortfolioService;
import com.nomisma.demo.portfolio.web.PortfolioSummaryResponse;
import com.nomisma.demo.portfolio.web.PortfolioWalletResponse;
import com.nomisma.demo.trading.domain.TradeHistoryItem;
import com.nomisma.demo.trading.domain.TradeSide;
import com.nomisma.demo.trading.infrastructure.TradingRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LlmContextServiceTests {

	@Mock
	private UserAccountRepository userAccountRepository;

	@Mock
	private PortfolioService portfolioService;

	@Mock
	private TradingRepository tradingRepository;

	@Mock
	private RedisAssetCacheService redisAssetCacheService;

	@Mock
	private AssetPriceHistoryRepository assetPriceHistoryRepository;

	private LlmContextService llmContextService;

	private AuthenticatedUser authenticatedUser;

	@BeforeEach
	void setUp() {
		llmContextService = new LlmContextService(
			userAccountRepository,
			portfolioService,
			tradingRepository,
			redisAssetCacheService,
			assetPriceHistoryRepository,
			new LlmProperties(
				"gemini-2.5-flash",
				"key",
				"https://generativelanguage.googleapis.com/v1beta",
				12,
				5,
				3,
				new LlmProperties.Prompts("system prompt")
			)
		);
		authenticatedUser = new AuthenticatedUser(UUID.randomUUID(), "user@example.com", "Satoshi", List.of("USER"));
	}

	@Test
	void buildMinimalContextIncludesRecentPriceTrendsForHeldAssets() throws Exception {
		when(userAccountRepository.findUserAccountById(authenticatedUser.userId())).thenReturn(
			Optional.of(new UserAccount(authenticatedUser.userId(), "user@example.com", "Satoshi", List.of("USER")))
		);
		when(portfolioService.getSummary(authenticatedUser)).thenReturn(
			new PortfolioSummaryResponse(new BigDecimal("1000"), new BigDecimal("1500"), 2)
		);
		when(portfolioService.getWallets(authenticatedUser)).thenReturn(
			List.of(
				new PortfolioWalletResponse("USD", "US Dollar", "FIAT", new BigDecimal("1000"), BigDecimal.ZERO, new BigDecimal("1000"), BigDecimal.ONE, new BigDecimal("1000")),
				new PortfolioWalletResponse("BTC", "Bitcoin", "CRYPTO", new BigDecimal("0.01"), BigDecimal.ZERO, new BigDecimal("0.01"), new BigDecimal("50000"), new BigDecimal("500"))
			)
		);
		when(tradingRepository.findTradeHistoryByUserId(authenticatedUser.userId(), 5)).thenReturn(
			List.of(new TradeHistoryItem(UUID.randomUUID(), TradeSide.BUY, "BTC", "USD", new BigDecimal("0.01"), new BigDecimal("50000"), new BigDecimal("500"), Instant.parse("2026-07-18T10:00:00Z")))
		);
		when(redisAssetCacheService.getLatestAssets()).thenReturn(
			Map.of("BTC", new ObjectMapper().readTree("{\"priceUsd\":51000,\"lastUpdatedAt\":\"2026-07-18T11:00:00Z\"}"))
		);
		when(assetPriceHistoryRepository.findRecentUsdTrendsBySymbols(List.of("BTC"), 3)).thenReturn(
			Map.of(
				"BTC",
				List.of(
					new AssetPriceTrendPoint("BTC", new BigDecimal("49000"), Instant.parse("2026-07-18T09:00:00Z"), "COINGECKO"),
					new AssetPriceTrendPoint("BTC", new BigDecimal("50000"), Instant.parse("2026-07-18T10:00:00Z"), "COINGECKO"),
					new AssetPriceTrendPoint("BTC", new BigDecimal("51000"), Instant.parse("2026-07-18T11:00:00Z"), "COINGECKO")
				)
			)
		);

		String promptBlock = llmContextService.buildMinimalContext(authenticatedUser).promptBlock();

		assertThat(promptBlock).contains("Recent Price Trends");
		assertThat(promptBlock).contains("BTC: 2026-07-18T09:00:00Z=49000");
		assertThat(promptBlock).contains("2026-07-18T11:00:00Z=51000");
	}
}
