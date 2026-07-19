package com.nomisma.demo.assets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nomisma.demo.assets.application.AssetRefreshException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;
import java.util.StringJoiner;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class CoinGeckoClient implements MarketDataProvider {

	private final RestClient restClient;
	private final ObjectMapper objectMapper;
	private final MarketDataProperties.CoinGeckoProperties coinGeckoProperties;

	public CoinGeckoClient(ObjectMapper objectMapper, MarketDataProperties marketDataProperties) {
		this.coinGeckoProperties = resolveCoinGeckoProperties(marketDataProperties);
		this.restClient = RestClient.builder().baseUrl(this.coinGeckoProperties.baseUrl()).build();
		this.objectMapper = objectMapper;
	}

	@Override
	public Map<String, MarketPriceSnapshot> fetchLatestPrices() {
		StringJoiner idJoiner = new StringJoiner(",");
		coinGeckoProperties.assetIdsBySymbol().values().forEach(idJoiner::add);

		String uri = UriComponentsBuilder.fromPath("/simple/price")
			.queryParam("ids", idJoiner.toString())
			.queryParam("vs_currencies", "usd")
			.queryParam("include_last_updated_at", "true")
			.build()
			.toUriString();

		String payload = restClient.get()
			.uri(uri)
			.header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
			.header(resolveApiKeyHeader(), coinGeckoProperties.apiKey())
			.retrieve()
			.body(String.class);

		if (payload == null || payload.isBlank()) {
			throw new AssetRefreshException("CoinGecko returned an empty price payload.");
		}

		return parsePricePayload(payload);
	}

	private Map<String, MarketPriceSnapshot> parsePricePayload(String payload) {
		try {
			JsonNode root = objectMapper.readTree(payload);
			Map<String, MarketPriceSnapshot> pricesBySymbol = new LinkedHashMap<>();

			for (Map.Entry<String, String> entry : coinGeckoProperties.assetIdsBySymbol().entrySet()) {
				JsonNode assetNode = root.get(entry.getValue());
				if (assetNode == null || assetNode.get("usd") == null) {
					continue;
				}

				BigDecimal priceUsd = assetNode.get("usd").decimalValue();
				Instant lastUpdatedAt = assetNode.hasNonNull("last_updated_at")
					? Instant.ofEpochSecond(assetNode.get("last_updated_at").asLong())
					: Instant.now();

				pricesBySymbol.put(
					entry.getKey(),
					new MarketPriceSnapshot(entry.getKey(), entry.getValue(), priceUsd, lastUpdatedAt)
				);
			}

			return pricesBySymbol;
		} catch (Exception exception) {
			throw new AssetRefreshException("Failed to parse the CoinGecko price payload.", exception);
		}
	}

	private String resolveApiKeyHeader() {
		String baseUrl = coinGeckoProperties.baseUrl().toLowerCase(Locale.ROOT);
		if (baseUrl.contains("pro-api.coingecko.com")) {
			return "x-cg-pro-api-key";
		}
		return "x-cg-demo-api-key";
	}

	private MarketDataProperties.CoinGeckoProperties resolveCoinGeckoProperties(
		MarketDataProperties marketDataProperties
	) {
		MarketDataProperties.CoinGeckoProperties configured = marketDataProperties.coinGecko();
		if (configured == null) {
			return new MarketDataProperties.CoinGeckoProperties(
				"https://api.coingecko.com/api/v3",
				"",
				Map.of()
			);
		}

		return new MarketDataProperties.CoinGeckoProperties(
			Objects.requireNonNullElse(configured.baseUrl(), "https://api.coingecko.com/api/v3"),
			Objects.requireNonNullElse(configured.apiKey(), ""),
			configured.assetIdsBySymbol()
		);
	}

}
