package com.nomisma.demo.llm.web;

import com.nomisma.demo.llm.domain.ChatRole;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "A persisted chat message.")
public record ChatMessageResponse(
	UUID messageId,
	ChatRole role,
	String content,
	String model,
	Integer inputTokens,
	Integer outputTokens,
	Instant createdAt
) {
}
