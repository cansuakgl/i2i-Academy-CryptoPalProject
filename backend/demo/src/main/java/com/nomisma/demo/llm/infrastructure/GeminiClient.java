package com.nomisma.demo.llm.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nomisma.demo.llm.LlmProperties;
import com.nomisma.demo.llm.application.LlmResponseParseException;
import com.nomisma.demo.llm.application.LlmUnavailableException;
import com.nomisma.demo.llm.domain.ChatMessageRecord;
import com.nomisma.demo.llm.domain.ChatRole;
import com.nomisma.demo.llm.domain.GeminiChatResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class GeminiClient {

	private final RestClient restClient;
	private final ObjectMapper objectMapper;
	private final LlmProperties llmProperties;

	public GeminiClient(ObjectMapper objectMapper, LlmProperties llmProperties) {
		this.restClient = RestClient.builder().baseUrl(llmProperties.baseUrl()).build();
		this.objectMapper = objectMapper;
		this.llmProperties = llmProperties;
	}

	public GeminiChatResponse generateReply(String systemInstruction, String freshContext, List<ChatMessageRecord> history, String userMessage) {
		Map<String, Object> requestBody = new LinkedHashMap<>();
		requestBody.put(
			"systemInstruction",
			Map.of("parts", List.of(Map.of("text", systemInstruction)))
		);
		requestBody.put("contents", buildContents(freshContext, history, userMessage));

		String payload;
		try {
			payload = restClient.post()
				.uri("/models/{model}:generateContent", llmProperties.model())
				.header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
				.header("x-goog-api-key", llmProperties.apiKey())
				.body(requestBody)
				.retrieve()
				.body(String.class);
		} catch (RestClientException exception) {
			throw new LlmUnavailableException("Gemini is temporarily unavailable.", exception);
		}

		if (payload == null || payload.isBlank()) {
			throw new LlmUnavailableException("Gemini returned an empty response.");
		}

		return parseResponse(payload);
	}

	private List<Map<String, Object>> buildContents(String freshContext, List<ChatMessageRecord> history, String userMessage) {
		List<Map<String, Object>> contents = new ArrayList<>();
		contents.add(userContent("Fresh account and market context:\n" + freshContext));

		for (ChatMessageRecord message : history) {
			if (message.role() == ChatRole.USER) {
				contents.add(userContent(message.content()));
			} else if (message.role() == ChatRole.ASSISTANT) {
				contents.add(modelContent(message.content()));
			}
		}

		contents.add(userContent(userMessage));
		return contents;
	}

	private Map<String, Object> userContent(String text) {
		return Map.of(
			"role", "user",
			"parts", List.of(Map.of("text", text))
		);
	}

	private Map<String, Object> modelContent(String text) {
		return Map.of(
			"role", "model",
			"parts", List.of(Map.of("text", text))
		);
	}

	private GeminiChatResponse parseResponse(String payload) {
		try {
			JsonNode root = objectMapper.readTree(payload);
			JsonNode textNode = root.at("/candidates/0/content/parts/0/text");
			if (textNode.isMissingNode() || textNode.asText().isBlank()) {
				throw new LlmResponseParseException("Gemini returned a response without assistant text.");
			}

			Integer inputTokens = root.at("/usageMetadata/promptTokenCount").isNumber()
				? root.at("/usageMetadata/promptTokenCount").intValue()
				: null;
			Integer outputTokens = root.at("/usageMetadata/candidatesTokenCount").isNumber()
				? root.at("/usageMetadata/candidatesTokenCount").intValue()
				: null;

			return new GeminiChatResponse(textNode.asText().trim(), inputTokens, outputTokens);
		} catch (LlmResponseParseException exception) {
			throw exception;
		} catch (Exception exception) {
			throw new LlmResponseParseException("Gemini returned an unparsable response.", exception);
		}
	}
}
