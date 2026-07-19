package com.nomisma.demo.llm.domain;

public record GeminiChatResponse(
	String text,
	Integer inputTokens,
	Integer outputTokens
) {
}
