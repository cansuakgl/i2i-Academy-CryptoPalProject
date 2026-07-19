package com.nomisma.demo.assets;

import com.fasterxml.jackson.databind.JsonNode;
import com.nomisma.demo.trading.application.AssetPriceUnavailableException;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class UsdAssetPricingService {

	private final RedisAssetCacheService assetCacheService;

	public UsdAssetPricingService(RedisAssetCacheService assetCacheService) {
		this.assetCacheService = assetCacheService;
	}

	public Optional<BigDecimal> findPriceUsd(String assetSymbol) {
		String normalizedSymbol = assetSymbol.trim().toUpperCase(Locale.ROOT);
		if ("USD".equals(normalizedSymbol)) {
			return Optional.of(BigDecimal.ONE);
		}

		return assetCacheService.getLatestAsset(normalizedSymbol)
			.map(this::extractPriceUsd);
	}

	public BigDecimal requirePriceUsd(String assetSymbol) {
		return findPriceUsd(assetSymbol)
			.orElseThrow(() -> new AssetPriceUnavailableException("A live USD price is not available for " + assetSymbol + "."));
	}

	private BigDecimal extractPriceUsd(JsonNode assetPayload) {
		JsonNode priceNode = assetPayload.get("priceUsd");
		if (priceNode == null || !priceNode.isNumber()) {
			throw new AssetPriceUnavailableException("The cached asset payload is missing a numeric priceUsd field.");
		}

		return priceNode.decimalValue();
	}
}
