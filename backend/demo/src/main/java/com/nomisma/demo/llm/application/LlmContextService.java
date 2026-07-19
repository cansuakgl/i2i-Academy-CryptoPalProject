package com.nomisma.demo.llm.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.nomisma.demo.assets.domain.AssetPriceTrendPoint;
import com.nomisma.demo.assets.infrastructure.AssetPriceHistoryRepository;
import com.nomisma.demo.assets.RedisAssetCacheService;
import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.auth.domain.UserAccount;
import com.nomisma.demo.auth.infrastructure.UserAccountRepository;
import com.nomisma.demo.llm.LlmProperties;
import com.nomisma.demo.llm.domain.MinimalLlmContext;
import com.nomisma.demo.portfolio.application.PortfolioService;
import com.nomisma.demo.portfolio.web.PortfolioSummaryResponse;
import com.nomisma.demo.portfolio.web.PortfolioWalletResponse;
import com.nomisma.demo.trading.domain.TradeHistoryItem;
import com.nomisma.demo.trading.infrastructure.TradingRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class LlmContextService {

	private final UserAccountRepository userAccountRepository;
	private final PortfolioService portfolioService;
	private final TradingRepository tradingRepository;
	private final RedisAssetCacheService redisAssetCacheService;
	private final AssetPriceHistoryRepository assetPriceHistoryRepository;
	private final LlmProperties llmProperties;

	public LlmContextService(
		UserAccountRepository userAccountRepository,
		PortfolioService portfolioService,
		TradingRepository tradingRepository,
		RedisAssetCacheService redisAssetCacheService,
		AssetPriceHistoryRepository assetPriceHistoryRepository,
		LlmProperties llmProperties
	) {
		this.userAccountRepository = userAccountRepository;
		this.portfolioService = portfolioService;
		this.tradingRepository = tradingRepository;
		this.redisAssetCacheService = redisAssetCacheService;
		this.assetPriceHistoryRepository = assetPriceHistoryRepository;
		this.llmProperties = llmProperties;
	}

	public MinimalLlmContext buildMinimalContext(AuthenticatedUser authenticatedUser) {
		UserAccount account = userAccountRepository.findUserAccountById(authenticatedUser.userId())
			.orElseThrow(() -> new ChatSessionNotFoundException("The authenticated user account could not be loaded."));
		PortfolioSummaryResponse summary = portfolioService.getSummary(authenticatedUser);
		List<PortfolioWalletResponse> wallets = portfolioService.getWallets(authenticatedUser);
		List<TradeHistoryItem> recentTrades = tradingRepository.findTradeHistoryByUserId(
			authenticatedUser.userId(),
			llmProperties.recentTradeLimit()
		);
		Map<String, JsonNode> latestAssets = redisAssetCacheService.getLatestAssets();
		List<String> trendingSymbols = wallets.stream()
			.filter(wallet -> !"USD".equals(wallet.assetSymbol()))
			.filter(wallet -> wallet.totalBalance() != null && wallet.totalBalance().signum() > 0)
			.map(PortfolioWalletResponse::assetSymbol)
			.toList();
		Map<String, List<AssetPriceTrendPoint>> recentTrends = assetPriceHistoryRepository.findRecentUsdTrendsBySymbols(
			trendingSymbols,
			llmProperties.recentTrendLimit()
		);

		StringBuilder builder = new StringBuilder();
		builder.append("Account Summary\n");
		builder.append("- User ID: ").append(account.userId()).append('\n');
		builder.append("- Email: ").append(account.email()).append('\n');
		builder.append("- Display name: ").append(account.displayName()).append('\n');
		builder.append("- Available USD balance: ").append(summary.availableUsdBalance()).append('\n');
		builder.append("- Total estimated USD value: ").append(summary.totalEstimatedValueUsd()).append("\n\n");

		builder.append("Wallet Holdings\n");
		if (wallets.isEmpty()) {
			builder.append("- No wallets found.\n");
		} else {
			for (PortfolioWalletResponse wallet : wallets) {
				builder.append("- ")
					.append(wallet.assetSymbol())
					.append(": available=")
					.append(wallet.availableBalance())
					.append(", total=")
					.append(wallet.totalBalance())
					.append(", estimatedUsd=")
					.append(wallet.estimatedValueUsd())
					.append('\n');
			}
		}

		builder.append("\nRecent Trades\n");
		if (recentTrades.isEmpty()) {
			builder.append("- No recent trades.\n");
		} else {
			for (TradeHistoryItem trade : recentTrades) {
				builder.append("- ")
					.append(trade.executedAt())
					.append(" ")
					.append(trade.side())
					.append(" ")
					.append(trade.quantity())
					.append(" ")
					.append(trade.assetSymbol())
					.append(" @ ")
					.append(trade.executionPrice())
					.append(" USD")
					.append('\n');
			}
		}

		builder.append("\nLatest Market Prices\n");
		latestAssets.entrySet().stream()
			.sorted(Comparator.comparing(Map.Entry::getKey))
			.forEach(entry -> builder.append("- ")
				.append(entry.getKey())
				.append(": priceUsd=")
				.append(entry.getValue().path("priceUsd").asText("unknown"))
				.append(", lastUpdatedAt=")
				.append(entry.getValue().path("lastUpdatedAt").asText("unknown"))
				.append('\n'));

		builder.append("\nRecent Price Trends\n");
		if (recentTrends.isEmpty()) {
			builder.append("- No historical price trends available for held assets.\n");
		} else {
			recentTrends.forEach((symbol, trendPoints) -> {
				builder.append("- ").append(symbol).append(": ");
				for (int index = 0; index < trendPoints.size(); index++) {
					AssetPriceTrendPoint point = trendPoints.get(index);
					builder.append(point.recordedAt())
						.append("=")
						.append(point.priceUsd());
					if (index < trendPoints.size() - 1) {
						builder.append(", ");
					}
				}
				builder.append('\n');
			});
		}

		return new MinimalLlmContext(builder.toString().trim());
	}
}
