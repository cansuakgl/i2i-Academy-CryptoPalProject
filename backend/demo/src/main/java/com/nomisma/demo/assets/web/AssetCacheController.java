package com.nomisma.demo.assets.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.nomisma.demo.assets.domain.AssetPriceTrendPoint;
import com.nomisma.demo.assets.infrastructure.AssetPriceHistoryRepository;
import com.nomisma.demo.assets.RedisAssetCacheService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/assets")
@Tag(name = "Assets")
public class AssetCacheController {

	private final RedisAssetCacheService assetCacheService;
	private final AssetPriceHistoryRepository assetPriceHistoryRepository;

	public AssetCacheController(
		RedisAssetCacheService assetCacheService,
		AssetPriceHistoryRepository assetPriceHistoryRepository
	) {
		this.assetCacheService = assetCacheService;
		this.assetPriceHistoryRepository = assetPriceHistoryRepository;
	}

	@GetMapping(value = "/latest", produces = MediaType.APPLICATION_JSON_VALUE)
	@Operation(summary = "Return the latest cached asset payloads from Redis.")
	@ApiResponse(responseCode = "200", description = "Latest assets returned.")
	public String getLatestAssets() {
		Map<String, JsonNode> assets = assetCacheService.getLatestAssets();
		StringJoiner json = new StringJoiner(",", "{", "}");
		assets.forEach((symbol, payload) -> json.add("\"" + symbol + "\":" + payload));
		return json.toString();
	}

	@GetMapping(value = "/latest/{symbol}", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseStatus(HttpStatus.OK)
	@Operation(summary = "Return the latest cached payload for a single asset symbol.")
	@ApiResponse(responseCode = "200", description = "Latest asset returned.")
	public String getLatestAsset(@PathVariable String symbol) {
		return assetCacheService.getLatestAsset(symbol.toUpperCase())
			.map(JsonNode::toString)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset was not found in cache."));
	}

	@GetMapping("/trends/{symbol}")
	@ResponseStatus(HttpStatus.OK)
	@Operation(summary = "Return recent persisted USD trend points for a single asset symbol.")
	@ApiResponse(responseCode = "200", description = "Asset trend returned.")
	public AssetTrendResponse getAssetTrend(
		@PathVariable String symbol,
		@RequestParam(defaultValue = "10") int limit
	) {
		int boundedLimit = Math.max(1, Math.min(limit, 50));
		String normalizedSymbol = symbol.toUpperCase();
		List<AssetPriceTrendPoint> points = assetPriceHistoryRepository
			.findRecentUsdTrendsBySymbols(List.of(normalizedSymbol), boundedLimit)
			.getOrDefault(normalizedSymbol, List.of());

		if (points.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset trend was not found.");
		}

		return new AssetTrendResponse(
			normalizedSymbol,
			points.size(),
			points.stream()
				.map(point -> new AssetTrendPointResponse(
					point.assetSymbol(),
					point.priceUsd(),
					point.recordedAt(),
					point.source()
				))
				.toList()
		);
	}
}
