package com.nomisma.demo.assets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

@ExtendWith(MockitoExtension.class)
class RedisAssetCacheServiceTests {

	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

	@Mock
	private StringRedisTemplate redisTemplate;

	@Mock
	private HashOperations<String, String, String> hashOperations;

	private RedisAssetCacheService assetCacheService;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		when(redisTemplate.opsForHash()).thenReturn((HashOperations<String, Object, Object>) (HashOperations<?, ?, ?>) hashOperations);
		assetCacheService = new RedisAssetCacheService(redisTemplate, OBJECT_MAPPER, "assets:latest");
	}

	@Test
	void replaceLatestAssetsOverwritesTheExistingHash() throws Exception {
		Map<String, JsonNode> assets = new LinkedHashMap<>();
		assets.put("BTC", OBJECT_MAPPER.readTree("{\"priceUsd\":118000.25}"));
		assets.put("ETH", OBJECT_MAPPER.readTree("{\"priceUsd\":6200.50}"));

		assetCacheService.replaceLatestAssets(assets);

		verify(redisTemplate).delete("assets:latest");
		verify(hashOperations).putAll(
			"assets:latest",
			Map.of(
				"BTC", "{\"priceUsd\":118000.25}",
				"ETH", "{\"priceUsd\":6200.5}"
			)
		);
	}

	@Test
	void getLatestAssetsReturnsEverySerializedAsset() throws Exception {
		when(hashOperations.entries("assets:latest"))
			.thenReturn(
				Map.of(
					"BTC", "{\"priceUsd\":118000.25}",
					"ETH", "{\"priceUsd\":6200.5}"
				)
			);

		Map<String, JsonNode> assets = assetCacheService.getLatestAssets();

		assertThat(assets.keySet()).containsExactlyInAnyOrder("BTC", "ETH");
		assertThat(assets.get("BTC").get("priceUsd").decimalValue()).isEqualByComparingTo("118000.25");
		assertThat(assets.get("ETH").get("priceUsd").decimalValue()).isEqualByComparingTo("6200.5");
	}
}
