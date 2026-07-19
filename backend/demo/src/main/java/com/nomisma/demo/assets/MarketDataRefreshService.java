package com.nomisma.demo.assets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nomisma.demo.assets.application.AssetRefreshException;
import com.nomisma.demo.assets.infrastructure.AssetPriceHistoryRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class MarketDataRefreshService {

	private static final String SOURCE = "COINGECKO";

	private final MarketDataProvider marketDataProvider;
	private final RedisAssetCacheService redisAssetCacheService;
	private final AssetPriceHistoryRepository assetPriceHistoryRepository;
	private final ObjectMapper objectMapper;

	public MarketDataRefreshService(
		MarketDataProvider marketDataProvider,
		RedisAssetCacheService redisAssetCacheService,
		AssetPriceHistoryRepository assetPriceHistoryRepository,
		ObjectMapper objectMapper
	) {
		this.marketDataProvider = marketDataProvider;
		this.redisAssetCacheService = redisAssetCacheService;
		this.assetPriceHistoryRepository = assetPriceHistoryRepository;
		this.objectMapper = objectMapper;
	}

	public void refreshLatestAssets() {
		Map<String, MarketPriceSnapshot> snapshotsBySymbol = marketDataProvider.fetchLatestPrices();
		if (snapshotsBySymbol.isEmpty()) {
			throw new AssetRefreshException("CoinGecko returned no supported assets to refresh.");
		}

		Map<String, JsonNode> redisPayloadsBySymbol = new LinkedHashMap<>();
		snapshotsBySymbol.forEach((symbol, snapshot) -> redisPayloadsBySymbol.put(symbol, toRedisPayload(snapshot)));

		redisAssetCacheService.replaceLatestAssets(redisPayloadsBySymbol);
		assetPriceHistoryRepository.recordPriceSnapshots(List.copyOf(snapshotsBySymbol.values()), SOURCE);
	}

	private JsonNode toRedisPayload(MarketPriceSnapshot snapshot) {
		return objectMapper.valueToTree(
			Map.of(
				"symbol", snapshot.symbol(),
				"priceUsd", snapshot.priceUsd(),
				"lastUpdatedAt", snapshot.lastUpdatedAt().toString(),
				"source", SOURCE
			)
		);
	}
}
