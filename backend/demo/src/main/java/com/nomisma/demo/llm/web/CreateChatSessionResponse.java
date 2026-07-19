package com.nomisma.demo.llm.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Created chat session with the initial user and assistant messages.")
public record CreateChatSessionResponse(
	UUID sessionId,
	String title,
	ChatMessageResponse userMessage,
	ChatMessageResponse assistantMessage
) {
}
