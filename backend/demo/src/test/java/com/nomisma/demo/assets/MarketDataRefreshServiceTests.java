package com.nomisma.demo.assets;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nomisma.demo.assets.infrastructure.AssetPriceHistoryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MarketDataRefreshServiceTests {

	@Mock
	private MarketDataProvider marketDataProvider;

	@Mock
	private RedisAssetCacheService redisAssetCacheService;

	@Mock
	private AssetPriceHistoryRepository assetPriceHistoryRepository;

	private MarketDataRefreshService marketDataRefreshService;

	@BeforeEach
	void setUp() {
		marketDataRefreshService = new MarketDataRefreshService(
			marketDataProvider,
			redisAssetCacheService,
			assetPriceHistoryRepository,
			new ObjectMapper()
		);
	}

	@Test
	void refreshLatestAssetsUpdatesRedisAndHistory() {
		when(marketDataProvider.fetchLatestPrices()).thenReturn(
			Map.of(
				"BTC",
				new MarketPriceSnapshot("BTC", "bitcoin", new BigDecimal("65000.12"), Instant.parse("2026-07-18T10:15:30Z"))
			)
		);

		marketDataRefreshService.refreshLatestAssets();

		verify(redisAssetCacheService).replaceLatestAssets(org.mockito.ArgumentMatchers.anyMap());
		verify(assetPriceHistoryRepository).recordPriceSnapshots(org.mockito.ArgumentMatchers.anyList(), org.mockito.ArgumentMatchers.eq("COINGECKO"));
	}
}
