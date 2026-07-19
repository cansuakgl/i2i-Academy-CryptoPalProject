package com.nomisma.demo.llm.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.llm.LlmProperties;
import com.nomisma.demo.llm.domain.ChatMessageRecord;
import com.nomisma.demo.llm.domain.ChatRole;
import com.nomisma.demo.llm.domain.ChatSessionRecord;
import com.nomisma.demo.llm.domain.GeminiChatResponse;
import com.nomisma.demo.llm.domain.MinimalLlmContext;
import com.nomisma.demo.llm.infrastructure.ChatRepository;
import com.nomisma.demo.llm.infrastructure.GeminiClient;
import com.nomisma.demo.llm.web.CreateChatSessionRequest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChatServiceTests {

	@Mock
	private ChatRepository chatRepository;

	@Mock
	private GeminiClient geminiClient;

	@Mock
	private LlmContextService llmContextService;

	private ChatService chatService;

	private AuthenticatedUser authenticatedUser;

	@BeforeEach
	void setUp() {
		chatService = new ChatService(
			chatRepository,
			geminiClient,
			llmContextService,
			new LlmProperties(
				"gemini-2.5-flash",
				"key",
				"https://generativelanguage.googleapis.com/v1beta",
				12,
				5,
				5,
				new LlmProperties.Prompts("system prompt")
			)
		);
		authenticatedUser = new AuthenticatedUser(UUID.randomUUID(), "user@example.com", "Satoshi", List.of("USER"));
	}

	@Test
	void createSessionGeneratesShortTitleAndAssistantReply() {
		UUID sessionId = UUID.randomUUID();
		ChatSessionRecord session = new ChatSessionRecord(sessionId, "How is my BTC doing today?", "ACTIVE", Instant.now(), Instant.now());
		when(chatRepository.createSession(any(), any())).thenReturn(session);
		when(chatRepository.createMessage(any(), any(), any(), any(), any(), any(), any()))
			.thenReturn(
				new ChatMessageRecord(UUID.randomUUID(), sessionId, ChatRole.USER, "How is my BTC doing today?", null, null, null, Instant.now()),
				new ChatMessageRecord(UUID.randomUUID(), sessionId, ChatRole.ASSISTANT, "BTC is up today.", "gemini-2.5-flash", 120, 42, Instant.now())
			);
		when(llmContextService.buildMinimalContext(authenticatedUser)).thenReturn(new MinimalLlmContext("context"));
		when(chatRepository.findRecentMessagesBySessionId(authenticatedUser.userId(), sessionId, 12)).thenReturn(List.of());
		when(geminiClient.generateReply(any(), any(), any(), any())).thenReturn(new GeminiChatResponse("BTC is up today.", 120, 42));

		var response = chatService.createSession(authenticatedUser, new CreateChatSessionRequest("How is my BTC doing today?"));

		assertThat(response.sessionId()).isEqualTo(sessionId);
		assertThat(response.title()).isEqualTo("How is my BTC doing today?");
		assertThat(response.assistantMessage().content()).isEqualTo("BTC is up today.");
	}
}
