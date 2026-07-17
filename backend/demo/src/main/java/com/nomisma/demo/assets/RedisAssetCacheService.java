package com.nomisma.demo.assets;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisAssetCacheService {

	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;
	private final String assetsHashKey;

	public RedisAssetCacheService(
		StringRedisTemplate redisTemplate,
		ObjectMapper objectMapper,
		@Value("${nomisma.redis.assets-hash-key}") String assetsHashKey
	) {
		this.redisTemplate = redisTemplate;
		this.objectMapper = objectMapper;
		this.assetsHashKey = assetsHashKey;
	}

	public void replaceLatestAssets(Map<String, JsonNode> assetsBySymbol) {
		HashOperations<String, String, String> hashOperations = redisTemplate.opsForHash();
		Map<String, String> serializedAssets = new LinkedHashMap<>();

		assetsBySymbol.forEach((symbol, payload) -> serializedAssets.put(symbol, serialize(payload)));

		redisTemplate.delete(assetsHashKey);
		if (!serializedAssets.isEmpty()) {
			hashOperations.putAll(assetsHashKey, serializedAssets);
		}
	}

	public void putLatestAsset(String symbol, JsonNode assetPayload) {
		redisTemplate.opsForHash().put(assetsHashKey, symbol, serialize(assetPayload));
	}

	public Optional<JsonNode> getLatestAsset(String symbol) {
		Object rawAsset = redisTemplate.opsForHash().get(assetsHashKey, symbol);
		if (rawAsset == null) {
			return Optional.empty();
		}

		return Optional.of(deserialize(rawAsset.toString()));
	}

	public Map<String, JsonNode> getLatestAssets() {
		Map<Object, Object> storedAssets = redisTemplate.opsForHash().entries(assetsHashKey);
		Map<String, JsonNode> assets = new LinkedHashMap<>();

		storedAssets.forEach((symbol, payload) -> assets.put(symbol.toString(), deserialize(payload.toString())));
		return assets;
	}

	public void clearLatestAssets() {
		redisTemplate.delete(assetsHashKey);
	}

	private String serialize(JsonNode assetPayload) {
		try {
			return objectMapper.writeValueAsString(assetPayload);
		} catch (JsonProcessingException exception) {
			throw new IllegalArgumentException("Failed to serialize asset payload for Redis", exception);
		}
	}

	private JsonNode deserialize(String assetPayload) {
		try {
			return objectMapper.readTree(assetPayload);
		} catch (JsonProcessingException exception) {
			throw new IllegalArgumentException("Failed to deserialize asset payload from Redis", exception);
		}
	}
}
