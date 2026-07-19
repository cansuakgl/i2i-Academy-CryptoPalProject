package com.nomisma.demo.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "llm")
public record LlmProperties(
	String model,
	String apiKey,
	String baseUrl,
	int historyLimit,
	int recentTradeLimit,
	int recentTrendLimit,
	Prompts prompts
) {
	public record Prompts(String systemInstruction) {
	}
}
