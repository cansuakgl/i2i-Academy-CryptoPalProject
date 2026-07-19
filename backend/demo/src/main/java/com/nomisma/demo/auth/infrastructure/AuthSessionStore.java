package com.nomisma.demo.auth.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nomisma.demo.auth.application.AuthProperties;
import com.nomisma.demo.auth.domain.AuthSession;
import java.util.Optional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AuthSessionStore {

	private static final String SESSION_KEY_PREFIX = "auth:session:";

	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;
	private final AuthProperties authProperties;

	public AuthSessionStore(
		StringRedisTemplate redisTemplate,
		ObjectMapper objectMapper,
		AuthProperties authProperties
	) {
		this.redisTemplate = redisTemplate;
		this.objectMapper = objectMapper;
		this.authProperties = authProperties;
	}

	public void save(AuthSession session) {
		redisTemplate.opsForValue().set(
			sessionKey(session.sessionId()),
			serialize(session),
			authProperties.sessionTtl()
		);
	}

	public Optional<AuthSession> findBySessionId(String sessionId) {
		String serializedSession = redisTemplate.opsForValue().get(sessionKey(sessionId));
		if (serializedSession == null) {
			return Optional.empty();
		}

		return Optional.of(deserialize(serializedSession));
	}

	public void deleteBySessionId(String sessionId) {
		redisTemplate.delete(sessionKey(sessionId));
	}

	private String serialize(AuthSession session) {
		try {
			return objectMapper.writeValueAsString(session);
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("Failed to serialize auth session.", exception);
		}
	}

	private AuthSession deserialize(String serializedSession) {
		try {
			return objectMapper.readValue(serializedSession, AuthSession.class);
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("Failed to deserialize auth session.", exception);
		}
	}

	private String sessionKey(String sessionId) {
		return SESSION_KEY_PREFIX + sessionId;
	}
}
