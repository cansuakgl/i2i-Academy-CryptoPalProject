package com.nomisma.demo.assets.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.nomisma.demo.assets.RedisAssetCacheService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/assets")
@Tag(name = "Assets")
public class AssetCacheController {

	private final RedisAssetCacheService assetCacheService;

	public AssetCacheController(RedisAssetCacheService assetCacheService) {
		this.assetCacheService = assetCacheService;
	}

	@GetMapping("/latest")
	@Operation(summary = "Return the latest cached asset payloads from Redis.")
	@ApiResponse(responseCode = "200", description = "Latest assets returned.")
	public Map<String, JsonNode> getLatestAssets() {
		return assetCacheService.getLatestAssets();
	}

	@GetMapping("/latest/{symbol}")
	@ResponseStatus(HttpStatus.OK)
	@Operation(summary = "Return the latest cached payload for a single asset symbol.")
	@ApiResponse(responseCode = "200", description = "Latest asset returned.")
	public JsonNode getLatestAsset(@PathVariable String symbol) {
		return assetCacheService.getLatestAsset(symbol.toUpperCase())
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset was not found in cache."));
	}
}
