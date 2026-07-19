package com.nomisma.demo.llm.domain;

import java.time.Instant;
import java.util.UUID;

public record ChatSessionRecord(
	UUID sessionId,
	String title,
	String status,
	Instant createdAt,
	Instant updatedAt
) {
}
