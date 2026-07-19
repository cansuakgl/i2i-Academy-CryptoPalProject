package com.nomisma.demo.trading.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nomisma.demo.trading.application.TradeProperties;
import com.nomisma.demo.trading.application.TradeQuoteStore;
import com.nomisma.demo.trading.domain.TradeQuote;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RedisTradeQuoteStore implements TradeQuoteStore {

	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;
	private final Duration quoteTtl;
	private final String quoteKeyPrefix;

	public RedisTradeQuoteStore(
		StringRedisTemplate redisTemplate,
		ObjectMapper objectMapper,
		TradeProperties tradeProperties
	) {
		this.redisTemplate = redisTemplate;
		this.objectMapper = objectMapper;
		this.quoteTtl = tradeProperties.quoteTtl();
		this.quoteKeyPrefix = tradeProperties.quoteKeyPrefix();
	}

	@Override
	public void save(TradeQuote quote) {
		redisTemplate.opsForValue().set(key(quote.quoteId()), serialize(quote), quoteTtl);
	}

	@Override
	public Optional<TradeQuote> findById(UUID quoteId) {
		String storedQuote = redisTemplate.opsForValue().get(key(quoteId));
		if (storedQuote == null) {
			return Optional.empty();
		}

		return Optional.of(deserialize(storedQuote));
	}

	@Override
	public void delete(UUID quoteId) {
		redisTemplate.delete(key(quoteId));
	}

	private String key(UUID quoteId) {
		return quoteKeyPrefix + quoteId;
	}

	private String serialize(TradeQuote quote) {
		try {
			return objectMapper.writeValueAsString(quote);
		} catch (JsonProcessingException exception) {
			throw new IllegalArgumentException("Failed to serialize trade quote for Redis.", exception);
		}
	}

	private TradeQuote deserialize(String quotePayload) {
		try {
			return objectMapper.readValue(quotePayload, TradeQuote.class);
		} catch (JsonProcessingException exception) {
			throw new IllegalArgumentException("Failed to deserialize trade quote from Redis.", exception);
		}
	}
}
