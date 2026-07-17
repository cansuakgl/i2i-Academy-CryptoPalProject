CREATE TABLE wallets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    asset_id UUID NOT NULL REFERENCES assets (id),
    available_balance NUMERIC(36, 18) NOT NULL DEFAULT 0,
    locked_balance NUMERIC(36, 18) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT wallets_user_asset_key UNIQUE (user_id, asset_id),
    CONSTRAINT wallets_available_balance_non_negative CHECK (available_balance >= 0),
    CONSTRAINT wallets_locked_balance_non_negative CHECK (locked_balance >= 0)
);

CREATE INDEX wallets_user_id_idx ON wallets (user_id);

CREATE TABLE trades (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    asset_id UUID NOT NULL REFERENCES assets (id),
    quote_asset_id UUID NOT NULL REFERENCES assets (id),
    side VARCHAR(4) NOT NULL,
    quantity NUMERIC(36, 18) NOT NULL,
    execution_price NUMERIC(36, 18) NOT NULL,
    gross_amount NUMERIC(36, 18) NOT NULL,
    executed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT trades_side_valid CHECK (side IN ('BUY', 'SELL')),
    CONSTRAINT trades_quantity_positive CHECK (quantity > 0),
    CONSTRAINT trades_execution_price_positive CHECK (execution_price > 0),
    CONSTRAINT trades_gross_amount_positive CHECK (gross_amount > 0),
    CONSTRAINT trades_distinct_assets CHECK (asset_id <> quote_asset_id)
);

CREATE INDEX trades_user_executed_at_idx ON trades (user_id, executed_at DESC);
CREATE INDEX trades_asset_executed_at_idx ON trades (asset_id, executed_at DESC);

CREATE TRIGGER wallets_set_updated_at
BEFORE UPDATE ON wallets
FOR EACH ROW EXECUTE FUNCTION set_updated_at();

ALTER TABLE wallets ENABLE ROW LEVEL SECURITY;
ALTER TABLE wallets FORCE ROW LEVEL SECURITY;

CREATE POLICY wallets_select_policy ON wallets
FOR SELECT
USING (app_is_admin() OR app_has_role('SUPPORT') OR user_id = app_current_user_id());

CREATE POLICY wallets_insert_policy ON wallets
FOR INSERT
WITH CHECK (app_is_admin() OR user_id = app_current_user_id());

CREATE POLICY wallets_update_policy ON wallets
FOR UPDATE
USING (app_is_admin() OR user_id = app_current_user_id())
WITH CHECK (app_is_admin() OR user_id = app_current_user_id());

CREATE POLICY wallets_delete_policy ON wallets
FOR DELETE
USING (app_is_admin());

ALTER TABLE trades ENABLE ROW LEVEL SECURITY;
ALTER TABLE trades FORCE ROW LEVEL SECURITY;

CREATE POLICY trades_select_policy ON trades
FOR SELECT
USING (app_is_admin() OR app_has_role('SUPPORT') OR user_id = app_current_user_id());

CREATE POLICY trades_insert_policy ON trades
FOR INSERT
WITH CHECK (app_is_admin() OR user_id = app_current_user_id());

CREATE POLICY trades_update_policy ON trades
FOR UPDATE
USING (app_is_admin())
WITH CHECK (app_is_admin());

CREATE POLICY trades_delete_policy ON trades
FOR DELETE
USING (app_is_admin());
