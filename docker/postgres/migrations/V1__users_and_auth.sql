CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE roles (
    id SMALLINT PRIMARY KEY,
    name VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT roles_name_key UNIQUE (name),
    CONSTRAINT roles_name_valid CHECK (name IN ('USER', 'SUPPORT', 'ADMIN'))
);

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(320) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    role_id SMALLINT NOT NULL REFERENCES roles (id),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT users_email_not_blank CHECK (btrim(email) <> ''),
    CONSTRAINT users_status_valid CHECK (status IN ('ACTIVE', 'SUSPENDED', 'DELETED'))
);

CREATE UNIQUE INDEX users_email_lower_key ON users (lower(email));
CREATE INDEX users_role_id_idx ON users (role_id);

CREATE TABLE user_credentials (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    password_hash VARCHAR(255) NOT NULL,
    password_updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT user_credentials_password_hash_not_blank CHECK (btrim(password_hash) <> '')
);

CREATE TABLE user_profiles (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    display_name VARCHAR(100),
    nationality VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMPTZ
);

CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION app_current_user_id()
RETURNS UUID AS $$
DECLARE
    raw_user_id TEXT;
BEGIN
    raw_user_id := nullif(current_setting('app.current_user_id', true), '');

    IF raw_user_id IS NULL THEN
        RETURN NULL;
    END IF;

    RETURN raw_user_id::UUID;
END;
$$ LANGUAGE plpgsql STABLE;

CREATE OR REPLACE FUNCTION app_has_role(required_role TEXT)
RETURNS BOOLEAN AS $$
BEGIN
    RETURN COALESCE(
        required_role = ANY (
            string_to_array(current_setting('app.current_user_roles', true), ',')
        ),
        FALSE
    );
END;
$$ LANGUAGE plpgsql STABLE;

CREATE OR REPLACE FUNCTION app_is_admin()
RETURNS BOOLEAN AS $$
BEGIN
    RETURN app_has_role('ADMIN');
END;
$$ LANGUAGE plpgsql STABLE;

CREATE OR REPLACE FUNCTION app_is_support_or_admin()
RETURNS BOOLEAN AS $$
BEGIN
    RETURN app_has_role('SUPPORT') OR app_has_role('ADMIN');
END;
$$ LANGUAGE plpgsql STABLE;

CREATE OR REPLACE FUNCTION protect_user_account_columns()
RETURNS TRIGGER AS $$
DECLARE
    email_changed BOOLEAN;
BEGIN
    email_changed := NEW.email IS DISTINCT FROM OLD.email;

    IF app_is_admin() THEN
        RETURN NEW;
    END IF;

    IF NEW.role_id IS DISTINCT FROM OLD.role_id THEN
        RAISE EXCEPTION 'Only admins can change user roles';
    END IF;

    IF NEW.status IS DISTINCT FROM OLD.status THEN
        RAISE EXCEPTION 'Only admins can change user status';
    END IF;

    IF NEW.email_verified IS DISTINCT FROM OLD.email_verified AND NOT email_changed THEN
        RAISE EXCEPTION 'Email verification cannot be changed directly';
    END IF;

    IF email_changed THEN
        NEW.email_verified = FALSE;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION soft_delete_user()
RETURNS TRIGGER AS $$
BEGIN
    IF current_setting('app.allow_hard_delete', true) = 'true' THEN
        RETURN OLD;
    END IF;

    UPDATE users
    SET deleted_at = COALESCE(deleted_at, CURRENT_TIMESTAMP),
        status = 'DELETED'
    WHERE id = OLD.id
      AND deleted_at IS NULL;

    UPDATE user_credentials
    SET deleted_at = COALESCE(deleted_at, CURRENT_TIMESTAMP)
    WHERE user_id = OLD.id
      AND deleted_at IS NULL;

    UPDATE user_profiles
    SET deleted_at = COALESCE(deleted_at, CURRENT_TIMESTAMP)
    WHERE user_id = OLD.id
      AND deleted_at IS NULL;

    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION soft_delete_user_credentials()
RETURNS TRIGGER AS $$
BEGIN
    IF current_setting('app.allow_hard_delete', true) = 'true' THEN
        RETURN OLD;
    END IF;

    UPDATE user_credentials
    SET deleted_at = COALESCE(deleted_at, CURRENT_TIMESTAMP)
    WHERE user_id = OLD.user_id
      AND deleted_at IS NULL;

    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION soft_delete_user_profile()
RETURNS TRIGGER AS $$
BEGIN
    IF current_setting('app.allow_hard_delete', true) = 'true' THEN
        RETURN OLD;
    END IF;

    UPDATE user_profiles
    SET deleted_at = COALESCE(deleted_at, CURRENT_TIMESTAMP)
    WHERE user_id = OLD.user_id
      AND deleted_at IS NULL;

    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION purge_deleted_users(retention_period INTERVAL DEFAULT INTERVAL '30 days')
RETURNS INTEGER AS $$
DECLARE
    deleted_count INTEGER;
BEGIN
    PERFORM set_config('app.current_user_roles', 'ADMIN', true);
    PERFORM set_config('app.allow_hard_delete', 'true', true);

    DELETE FROM users
    WHERE deleted_at IS NOT NULL
      AND deleted_at < CURRENT_TIMESTAMP - retention_period;

    GET DIAGNOSTICS deleted_count = ROW_COUNT;
    RETURN deleted_count;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER users_protect_account_columns
BEFORE UPDATE ON users
FOR EACH ROW EXECUTE FUNCTION protect_user_account_columns();

CREATE TRIGGER users_soft_delete
BEFORE DELETE ON users
FOR EACH ROW EXECUTE FUNCTION soft_delete_user();

CREATE TRIGGER users_set_updated_at
BEFORE UPDATE ON users
FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER user_credentials_set_updated_at
BEFORE UPDATE ON user_credentials
FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER user_credentials_soft_delete
BEFORE DELETE ON user_credentials
FOR EACH ROW EXECUTE FUNCTION soft_delete_user_credentials();

CREATE TRIGGER user_profiles_set_updated_at
BEFORE UPDATE ON user_profiles
FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER user_profiles_soft_delete
BEFORE DELETE ON user_profiles
FOR EACH ROW EXECUTE FUNCTION soft_delete_user_profile();

INSERT INTO roles (id, name) VALUES
    (1, 'USER'),
    (2, 'SUPPORT'),
    (3, 'ADMIN');

ALTER TABLE users ENABLE ROW LEVEL SECURITY;
ALTER TABLE users FORCE ROW LEVEL SECURITY;

CREATE POLICY users_select_policy ON users
FOR SELECT
USING (app_is_admin() OR (deleted_at IS NULL AND (app_has_role('SUPPORT') OR id = app_current_user_id())));

CREATE POLICY users_insert_policy ON users
FOR INSERT
WITH CHECK (app_is_admin() OR id = app_current_user_id());

CREATE POLICY users_update_policy ON users
FOR UPDATE
USING (app_is_admin() OR (deleted_at IS NULL AND id = app_current_user_id()))
WITH CHECK (app_is_admin() OR (deleted_at IS NULL AND id = app_current_user_id()));

CREATE POLICY users_delete_policy ON users
FOR DELETE
USING (app_is_admin());

ALTER TABLE user_credentials ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_credentials FORCE ROW LEVEL SECURITY;

CREATE POLICY user_credentials_select_policy ON user_credentials
FOR SELECT
USING (app_is_admin());

CREATE POLICY user_credentials_insert_policy ON user_credentials
FOR INSERT
WITH CHECK (app_is_admin() OR user_id = app_current_user_id());

CREATE POLICY user_credentials_update_policy ON user_credentials
FOR UPDATE
USING (app_is_admin() OR (deleted_at IS NULL AND user_id = app_current_user_id()))
WITH CHECK (app_is_admin() OR (deleted_at IS NULL AND user_id = app_current_user_id()));

CREATE POLICY user_credentials_delete_policy ON user_credentials
FOR DELETE
USING (app_is_admin());

ALTER TABLE user_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_profiles FORCE ROW LEVEL SECURITY;

CREATE POLICY user_profiles_select_policy ON user_profiles
FOR SELECT
USING (app_is_admin() OR (deleted_at IS NULL AND (app_has_role('SUPPORT') OR user_id = app_current_user_id())));

CREATE POLICY user_profiles_insert_policy ON user_profiles
FOR INSERT
WITH CHECK (app_is_admin() OR user_id = app_current_user_id());

CREATE POLICY user_profiles_update_policy ON user_profiles
FOR UPDATE
USING (app_is_admin() OR (deleted_at IS NULL AND user_id = app_current_user_id()))
WITH CHECK (app_is_admin() OR (deleted_at IS NULL AND user_id = app_current_user_id()));

CREATE POLICY user_profiles_delete_policy ON user_profiles
FOR DELETE
USING (app_is_admin());
