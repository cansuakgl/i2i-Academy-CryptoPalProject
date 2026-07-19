package com.nomisma.demo.assets;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nomisma.market-data")
public record MarketDataProperties(
	long refreshIntervalMs,
	CoinGeckoProperties coinGecko
) {
	public record CoinGeckoProperties(
		String baseUrl,
		String apiKey,
		Map<String, String> assetIdsBySymbol
	) {
		public CoinGeckoProperties {
			assetIdsBySymbol = assetIdsBySymbol == null ? new LinkedHashMap<>() : new LinkedHashMap<>(assetIdsBySymbol);
		}
	}
}
