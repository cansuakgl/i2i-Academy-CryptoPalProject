package com.nomisma.demo.llm.infrastructure;

import com.nomisma.demo.auth.infrastructure.DatabaseSessionContext;
import com.nomisma.demo.llm.domain.ChatMessageRecord;
import com.nomisma.demo.llm.domain.ChatRole;
import com.nomisma.demo.llm.domain.ChatSessionRecord;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ChatRepository {

	private static final RowMapper<ChatSessionRecord> CHAT_SESSION_ROW_MAPPER = (resultSet, rowNum) ->
		new ChatSessionRecord(
			resultSet.getObject("id", UUID.class),
			resultSet.getString("title"),
			resultSet.getString("status"),
			resultSet.getTimestamp("created_at").toInstant(),
			resultSet.getTimestamp("updated_at").toInstant()
		);

	private static final RowMapper<ChatMessageRecord> CHAT_MESSAGE_ROW_MAPPER = (resultSet, rowNum) ->
		new ChatMessageRecord(
			resultSet.getObject("id", UUID.class),
			resultSet.getObject("session_id", UUID.class),
			ChatRole.valueOf(resultSet.getString("role")),
			resultSet.getString("content"),
			resultSet.getString("model"),
			(Integer) resultSet.getObject("input_tokens"),
			(Integer) resultSet.getObject("output_tokens"),
			resultSet.getTimestamp("created_at").toInstant()
		);

	private final NamedParameterJdbcTemplate jdbcTemplate;
	private final DatabaseSessionContext databaseSessionContext;

	public ChatRepository(
		NamedParameterJdbcTemplate jdbcTemplate,
		DatabaseSessionContext databaseSessionContext
	) {
		this.jdbcTemplate = jdbcTemplate;
		this.databaseSessionContext = databaseSessionContext;
	}

	public ChatSessionRecord createSession(UUID userId, String title) {
		return databaseSessionContext.runAsUser(userId, List.of("USER"), () -> {
			UUID sessionId = UUID.randomUUID();
			Instant now = Instant.now();
			jdbcTemplate.update(
				"""
				INSERT INTO llm_chat_sessions (id, user_id, title, status, created_at, updated_at)
				VALUES (:sessionId, :userId, :title, 'ACTIVE', :createdAt, :updatedAt)
				""",
				new MapSqlParameterSource()
					.addValue("sessionId", sessionId)
					.addValue("userId", userId)
					.addValue("title", title)
					.addValue("createdAt", Timestamp.from(now))
					.addValue("updatedAt", Timestamp.from(now))
			);

			return new ChatSessionRecord(sessionId, title, "ACTIVE", now, now);
		});
	}

	public ChatMessageRecord createMessage(
		UUID userId,
		UUID sessionId,
		ChatRole role,
		String content,
		String model,
		Integer inputTokens,
		Integer outputTokens
	) {
		return databaseSessionContext.runAsUser(userId, List.of("USER"), () -> {
			UUID messageId = UUID.randomUUID();
			Instant now = Instant.now();
			jdbcTemplate.update(
				"""
				INSERT INTO llm_chat_messages (
				    id,
				    session_id,
				    role,
				    content,
				    model,
				    input_tokens,
				    output_tokens,
				    metadata,
				    created_at
				)
				VALUES (
				    :messageId,
				    :sessionId,
				    :role,
				    :content,
				    :model,
				    :inputTokens,
				    :outputTokens,
				    CAST(:metadata AS jsonb),
				    :createdAt
				)
				""",
				new MapSqlParameterSource()
					.addValue("messageId", messageId)
					.addValue("sessionId", sessionId)
					.addValue("role", role.name())
					.addValue("content", content)
					.addValue("model", model)
					.addValue("inputTokens", inputTokens)
					.addValue("outputTokens", outputTokens)
					.addValue("metadata", "{}")
					.addValue("createdAt", Timestamp.from(now))
			);

			jdbcTemplate.update(
				"""
				UPDATE llm_chat_sessions
				SET updated_at = :updatedAt
				WHERE id = :sessionId
				""",
				new MapSqlParameterSource()
					.addValue("sessionId", sessionId)
					.addValue("updatedAt", Timestamp.from(now))
			);

			return new ChatMessageRecord(messageId, sessionId, role, content, model, inputTokens, outputTokens, now);
		});
	}

	public Optional<ChatSessionRecord> findSessionById(UUID userId, UUID sessionId) {
		return databaseSessionContext.runAsUser(userId, List.of("USER"), () ->
			jdbcTemplate.query(
				"""
				SELECT id, title, status, created_at, updated_at
				FROM llm_chat_sessions
				WHERE id = :sessionId
				""",
				new MapSqlParameterSource("sessionId", sessionId),
				CHAT_SESSION_ROW_MAPPER
			).stream().findFirst()
		);
	}

	public List<ChatSessionRecord> findSessionsByUserId(UUID userId) {
		return databaseSessionContext.runAsUser(userId, List.of("USER"), () ->
			jdbcTemplate.query(
				"""
				SELECT id, title, status, created_at, updated_at
				FROM llm_chat_sessions
				WHERE user_id = :userId
				ORDER BY updated_at DESC
				""",
				new MapSqlParameterSource("userId", userId),
				CHAT_SESSION_ROW_MAPPER
			)
		);
	}

	public List<ChatMessageRecord> findMessagesBySessionId(UUID userId, UUID sessionId) {
		return databaseSessionContext.runAsUser(userId, List.of("USER"), () ->
			jdbcTemplate.query(
				"""
				SELECT id, session_id, role, content, model, input_tokens, output_tokens, created_at
				FROM llm_chat_messages
				WHERE session_id = :sessionId
				ORDER BY created_at ASC
				""",
				new MapSqlParameterSource("sessionId", sessionId),
				CHAT_MESSAGE_ROW_MAPPER
			)
		);
	}

	public List<ChatMessageRecord> findRecentMessagesBySessionId(UUID userId, UUID sessionId, int limit) {
		return databaseSessionContext.runAsUser(userId, List.of("USER"), () ->
			jdbcTemplate.query(
				"""
				SELECT id, session_id, role, content, model, input_tokens, output_tokens, created_at
				FROM (
				    SELECT id, session_id, role, content, model, input_tokens, output_tokens, created_at
				    FROM llm_chat_messages
				    WHERE session_id = :sessionId
				    ORDER BY created_at DESC
				    LIMIT :limit
				) recent_messages
				ORDER BY created_at ASC
				""",
				new MapSqlParameterSource()
					.addValue("sessionId", sessionId)
					.addValue("limit", limit),
				CHAT_MESSAGE_ROW_MAPPER
			)
		);
	}
}
