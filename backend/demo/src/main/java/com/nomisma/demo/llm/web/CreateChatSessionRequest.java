package com.nomisma.demo.llm.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request payload for creating a chat session with the first user message.")
public record CreateChatSessionRequest(
	@NotBlank
	@Schema(example = "How has my portfolio changed today?")
	String message
) {
}
