package com.nomisma.demo.llm.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Lightweight chat session summary.")
public record ChatSessionListItemResponse(
	UUID sessionId,
	String title,
	String status,
	Instant createdAt,
	Instant updatedAt
) {
}
