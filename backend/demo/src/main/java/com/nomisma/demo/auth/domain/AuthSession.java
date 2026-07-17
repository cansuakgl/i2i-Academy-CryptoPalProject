package com.nomisma.demo.auth.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AuthSession(
	String sessionId,
	UUID userId,
	String email,
	String displayName,
	List<String> roles,
	Instant createdAt,
	Instant expiresAt
) {
}
