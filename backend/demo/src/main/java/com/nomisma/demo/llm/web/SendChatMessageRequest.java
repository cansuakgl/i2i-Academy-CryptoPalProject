package com.nomisma.demo.llm.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request payload for sending a follow-up user message to an existing chat session.")
public record SendChatMessageRequest(
	@NotBlank
	@Schema(example = "Can you summarize my last five trades?")
	String message
) {
}
