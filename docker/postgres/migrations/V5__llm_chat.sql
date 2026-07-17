CREATE TABLE llm_chat_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT llm_chat_sessions_status_valid CHECK (status IN ('ACTIVE', 'ARCHIVED'))
);

CREATE INDEX llm_chat_sessions_user_updated_at_idx
    ON llm_chat_sessions (user_id, updated_at DESC);

CREATE TABLE llm_chat_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id UUID NOT NULL REFERENCES llm_chat_sessions (id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    model VARCHAR(100),
    input_tokens INTEGER,
    output_tokens INTEGER,
    metadata JSONB NOT NULL DEFAULT '{}'::JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT llm_chat_messages_role_valid CHECK (role IN ('SYSTEM', 'USER', 'ASSISTANT', 'TOOL')),
    CONSTRAINT llm_chat_messages_content_not_blank CHECK (btrim(content) <> ''),
    CONSTRAINT llm_chat_messages_input_tokens_non_negative CHECK (input_tokens IS NULL OR input_tokens >= 0),
    CONSTRAINT llm_chat_messages_output_tokens_non_negative CHECK (output_tokens IS NULL OR output_tokens >= 0)
);

CREATE INDEX llm_chat_messages_session_created_at_idx
    ON llm_chat_messages (session_id, created_at ASC);

CREATE TRIGGER llm_chat_sessions_set_updated_at
BEFORE UPDATE ON llm_chat_sessions
FOR EACH ROW EXECUTE FUNCTION set_updated_at();

ALTER TABLE llm_chat_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE llm_chat_sessions FORCE ROW LEVEL SECURITY;

CREATE POLICY llm_chat_sessions_select_policy ON llm_chat_sessions
FOR SELECT
USING (app_is_admin() OR app_has_role('SUPPORT') OR user_id = app_current_user_id());

CREATE POLICY llm_chat_sessions_insert_policy ON llm_chat_sessions
FOR INSERT
WITH CHECK (app_is_admin() OR user_id = app_current_user_id());

CREATE POLICY llm_chat_sessions_update_policy ON llm_chat_sessions
FOR UPDATE
USING (app_is_admin() OR user_id = app_current_user_id())
WITH CHECK (app_is_admin() OR user_id = app_current_user_id());

CREATE POLICY llm_chat_sessions_delete_policy ON llm_chat_sessions
FOR DELETE
USING (app_is_admin() OR user_id = app_current_user_id());

ALTER TABLE llm_chat_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE llm_chat_messages FORCE ROW LEVEL SECURITY;

CREATE POLICY llm_chat_messages_select_policy ON llm_chat_messages
FOR SELECT
USING (
    app_is_admin()
    OR EXISTS (
        SELECT 1
        FROM llm_chat_sessions chat_session
        WHERE chat_session.id = llm_chat_messages.session_id
          AND (app_has_role('SUPPORT') OR chat_session.user_id = app_current_user_id())
    )
);

CREATE POLICY llm_chat_messages_insert_policy ON llm_chat_messages
FOR INSERT
WITH CHECK (
    app_is_admin()
    OR EXISTS (
        SELECT 1
        FROM llm_chat_sessions chat_session
        WHERE chat_session.id = llm_chat_messages.session_id
          AND chat_session.user_id = app_current_user_id()
    )
);

CREATE POLICY llm_chat_messages_update_policy ON llm_chat_messages
FOR UPDATE
USING (
    app_is_admin()
    OR EXISTS (
        SELECT 1
        FROM llm_chat_sessions chat_session
        WHERE chat_session.id = llm_chat_messages.session_id
          AND chat_session.user_id = app_current_user_id()
    )
)
WITH CHECK (
    app_is_admin()
    OR EXISTS (
        SELECT 1
        FROM llm_chat_sessions chat_session
        WHERE chat_session.id = llm_chat_messages.session_id
          AND chat_session.user_id = app_current_user_id()
    )
);

CREATE POLICY llm_chat_messages_delete_policy ON llm_chat_messages
FOR DELETE
USING (
    app_is_admin()
    OR EXISTS (
        SELECT 1
        FROM llm_chat_sessions chat_session
        WHERE chat_session.id = llm_chat_messages.session_id
          AND chat_session.user_id = app_current_user_id()
    )
);
