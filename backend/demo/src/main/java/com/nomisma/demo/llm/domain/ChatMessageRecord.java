package com.nomisma.demo.llm.domain;

import java.time.Instant;
import java.util.UUID;

public record ChatMessageRecord(
	UUID messageId,
	UUID sessionId,
	ChatRole role,
	String content,
	String model,
	Integer inputTokens,
	Integer outputTokens,
	Instant createdAt
) {
}
