package com.nomisma.demo.llm.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(description = "A chat session with its persisted messages.")
public record ChatSessionDetailResponse(
	UUID sessionId,
	String title,
	String status,
	List<ChatMessageResponse> messages
) {
}
