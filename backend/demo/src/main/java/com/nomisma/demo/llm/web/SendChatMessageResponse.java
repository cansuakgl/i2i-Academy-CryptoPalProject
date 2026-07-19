package com.nomisma.demo.llm.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "User message plus the assistant reply for an existing chat session.")
public record SendChatMessageResponse(
	UUID sessionId,
	ChatMessageResponse userMessage,
	ChatMessageResponse assistantMessage
) {
}
