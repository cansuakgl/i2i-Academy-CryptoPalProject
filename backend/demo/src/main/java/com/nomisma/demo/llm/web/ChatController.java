package com.nomisma.demo.llm.web;

import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.auth.web.CurrentAuthenticatedUser;
import com.nomisma.demo.common.api.ApiErrorResponse;
import com.nomisma.demo.llm.application.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat/sessions")
@Tag(name = "Chat")
public class ChatController {

	private final ChatService chatService;

	public ChatController(ChatService chatService) {
		this.chatService = chatService;
	}

	@PostMapping
	@SecurityRequirement(name = "sessionCookieAuth")
	@Operation(summary = "Create a new chat session with the first user message and assistant reply.")
	@ApiResponse(responseCode = "200", description = "Chat session created.")
	@ApiResponse(
		responseCode = "503",
		description = "LLM unavailable.",
		content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
	)
	public CreateChatSessionResponse createSession(
		@CurrentAuthenticatedUser AuthenticatedUser authenticatedUser,
		@Valid @RequestBody CreateChatSessionRequest request
	) {
		return chatService.createSession(authenticatedUser, request);
	}

	@GetMapping
	@SecurityRequirement(name = "sessionCookieAuth")
	@Operation(summary = "List chat sessions for the authenticated user.")
	@ApiResponse(responseCode = "200", description = "Chat sessions returned.")
	public List<ChatSessionListItemResponse> listSessions(@CurrentAuthenticatedUser AuthenticatedUser authenticatedUser) {
		return chatService.listSessions(authenticatedUser);
	}

	@GetMapping("/{sessionId}/messages")
	@SecurityRequirement(name = "sessionCookieAuth")
	@Operation(summary = "Return all persisted messages for a chat session.")
	@ApiResponse(responseCode = "200", description = "Session messages returned.")
	public ChatSessionDetailResponse getMessages(
		@CurrentAuthenticatedUser AuthenticatedUser authenticatedUser,
		@PathVariable UUID sessionId
	) {
		return chatService.getSessionMessages(authenticatedUser, sessionId);
	}

	@PostMapping("/{sessionId}/messages")
	@SecurityRequirement(name = "sessionCookieAuth")
	@Operation(summary = "Append a user message to a session and return the assistant reply.")
	@ApiResponse(responseCode = "200", description = "Assistant reply returned.")
	public SendChatMessageResponse sendMessage(
		@CurrentAuthenticatedUser AuthenticatedUser authenticatedUser,
		@PathVariable UUID sessionId,
		@Valid @RequestBody SendChatMessageRequest request
	) {
		return chatService.sendMessage(authenticatedUser, sessionId, request);
	}
}
