package com.nomisma.demo.llm.application;

import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.llm.LlmProperties;
import com.nomisma.demo.llm.domain.ChatMessageRecord;
import com.nomisma.demo.llm.domain.ChatRole;
import com.nomisma.demo.llm.domain.ChatSessionRecord;
import com.nomisma.demo.llm.domain.GeminiChatResponse;
import com.nomisma.demo.llm.domain.MinimalLlmContext;
import com.nomisma.demo.llm.infrastructure.ChatRepository;
import com.nomisma.demo.llm.infrastructure.GeminiClient;
import com.nomisma.demo.llm.web.ChatMessageResponse;
import com.nomisma.demo.llm.web.ChatSessionDetailResponse;
import com.nomisma.demo.llm.web.ChatSessionListItemResponse;
import com.nomisma.demo.llm.web.CreateChatSessionRequest;
import com.nomisma.demo.llm.web.CreateChatSessionResponse;
import com.nomisma.demo.llm.web.SendChatMessageRequest;
import com.nomisma.demo.llm.web.SendChatMessageResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatService {

	private final ChatRepository chatRepository;
	private final GeminiClient geminiClient;
	private final LlmContextService llmContextService;
	private final LlmProperties llmProperties;

	public ChatService(
		ChatRepository chatRepository,
		GeminiClient geminiClient,
		LlmContextService llmContextService,
		LlmProperties llmProperties
	) {
		this.chatRepository = chatRepository;
		this.geminiClient = geminiClient;
		this.llmContextService = llmContextService;
		this.llmProperties = llmProperties;
	}

	@Transactional
	public CreateChatSessionResponse createSession(AuthenticatedUser authenticatedUser, CreateChatSessionRequest request) {
		String userMessage = requireMessage(request.message());
		ChatSessionRecord session = chatRepository.createSession(authenticatedUser.userId(), generateTitle(userMessage));

		ChatMessageRecord savedUserMessage = chatRepository.createMessage(
			authenticatedUser.userId(),
			session.sessionId(),
			ChatRole.USER,
			userMessage,
			null,
			null,
			null
		);

		GeminiChatResponse geminiResponse = requestAssistantReply(authenticatedUser, session.sessionId(), userMessage);
		ChatMessageRecord savedAssistantMessage = chatRepository.createMessage(
			authenticatedUser.userId(),
			session.sessionId(),
			ChatRole.ASSISTANT,
			geminiResponse.text(),
			llmProperties.model(),
			geminiResponse.inputTokens(),
			geminiResponse.outputTokens()
		);

		return new CreateChatSessionResponse(
			session.sessionId(),
			session.title(),
			toMessageResponse(savedUserMessage),
			toMessageResponse(savedAssistantMessage)
		);
	}

	public List<ChatSessionListItemResponse> listSessions(AuthenticatedUser authenticatedUser) {
		return chatRepository.findSessionsByUserId(authenticatedUser.userId()).stream()
			.map(session -> new ChatSessionListItemResponse(
				session.sessionId(),
				session.title(),
				session.status(),
				session.createdAt(),
				session.updatedAt()
			))
			.toList();
	}

	public ChatSessionDetailResponse getSessionMessages(AuthenticatedUser authenticatedUser, UUID sessionId) {
		ChatSessionRecord session = requireSession(authenticatedUser, sessionId);
		List<ChatMessageResponse> messages = chatRepository.findMessagesBySessionId(authenticatedUser.userId(), sessionId).stream()
			.map(this::toMessageResponse)
			.toList();

		return new ChatSessionDetailResponse(session.sessionId(), session.title(), session.status(), messages);
	}

	@Transactional
	public SendChatMessageResponse sendMessage(
		AuthenticatedUser authenticatedUser,
		UUID sessionId,
		SendChatMessageRequest request
	) {
		requireSession(authenticatedUser, sessionId);
		String userMessage = requireMessage(request.message());

		ChatMessageRecord savedUserMessage = chatRepository.createMessage(
			authenticatedUser.userId(),
			sessionId,
			ChatRole.USER,
			userMessage,
			null,
			null,
			null
		);

		GeminiChatResponse geminiResponse = requestAssistantReply(authenticatedUser, sessionId, userMessage);
		ChatMessageRecord savedAssistantMessage = chatRepository.createMessage(
			authenticatedUser.userId(),
			sessionId,
			ChatRole.ASSISTANT,
			geminiResponse.text(),
			llmProperties.model(),
			geminiResponse.inputTokens(),
			geminiResponse.outputTokens()
		);

		return new SendChatMessageResponse(
			sessionId,
			toMessageResponse(savedUserMessage),
			toMessageResponse(savedAssistantMessage)
		);
	}

	private GeminiChatResponse requestAssistantReply(AuthenticatedUser authenticatedUser, UUID sessionId, String currentUserMessage) {
		MinimalLlmContext freshContext = llmContextService.buildMinimalContext(authenticatedUser);
		List<ChatMessageRecord> history = new ArrayList<>(chatRepository.findRecentMessagesBySessionId(
			authenticatedUser.userId(),
			sessionId,
			llmProperties.historyLimit()
		));
		if (!history.isEmpty()) {
			ChatMessageRecord lastMessage = history.getLast();
			if (lastMessage.role() == ChatRole.USER && lastMessage.content().equals(currentUserMessage)) {
				history.remove(history.size() - 1);
			}
		}

		return geminiClient.generateReply(
			llmProperties.prompts().systemInstruction(),
			freshContext.promptBlock(),
			history,
			currentUserMessage
		);
	}

	private ChatSessionRecord requireSession(AuthenticatedUser authenticatedUser, UUID sessionId) {
		return chatRepository.findSessionById(authenticatedUser.userId(), sessionId)
			.orElseThrow(() -> new ChatSessionNotFoundException("Chat session was not found."));
	}

	private String requireMessage(String message) {
		if (message == null || message.isBlank()) {
			throw new InvalidChatMessageException("Chat message cannot be blank.");
		}
		return message.trim();
	}

	private String generateTitle(String firstMessage) {
		String normalized = firstMessage.trim().replaceAll("\\s+", " ");
		if (normalized.length() <= 60) {
			return normalized;
		}
		return normalized.substring(0, 57).trim() + "...";
	}

	private ChatMessageResponse toMessageResponse(ChatMessageRecord message) {
		return new ChatMessageResponse(
			message.messageId(),
			message.role(),
			message.content(),
			message.model(),
			message.inputTokens(),
			message.outputTokens(),
			message.createdAt()
		);
	}
}
