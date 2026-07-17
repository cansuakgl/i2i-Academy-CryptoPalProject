CREATE TABLE assets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    symbol VARCHAR(20) NOT NULL,
    name VARCHAR(100) NOT NULL,
    asset_type VARCHAR(10) NOT NULL,
    decimal_places SMALLINT NOT NULL,
    is_tradeable BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT assets_symbol_not_blank CHECK (btrim(symbol) <> ''),
    CONSTRAINT assets_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT assets_type_valid CHECK (asset_type IN ('CRYPTO', 'FIAT')),
    CONSTRAINT assets_decimal_places_valid CHECK (decimal_places BETWEEN 0 AND 18)
);

CREATE UNIQUE INDEX assets_symbol_upper_key ON assets (upper(symbol));

CREATE TABLE asset_price_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    asset_id UUID NOT NULL REFERENCES assets (id),
    quote_asset_id UUID NOT NULL REFERENCES assets (id),
    price NUMERIC(36, 18) NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    source VARCHAR(30) NOT NULL,
    CONSTRAINT asset_price_history_price_positive CHECK (price > 0),
    CONSTRAINT asset_price_history_source_not_blank CHECK (btrim(source) <> ''),
    CONSTRAINT asset_price_history_distinct_assets CHECK (asset_id <> quote_asset_id)
);

CREATE INDEX asset_price_history_pair_recorded_at_idx
    ON asset_price_history (asset_id, quote_asset_id, recorded_at DESC);

CREATE TRIGGER assets_set_updated_at
BEFORE UPDATE ON assets
FOR EACH ROW EXECUTE FUNCTION set_updated_at();

INSERT INTO assets (symbol, name, asset_type, decimal_places) VALUES
    ('USD', 'US Dollar', 'FIAT', 2),
    ('BTC', 'Bitcoin', 'CRYPTO', 8),
    ('ETH', 'Ethereum', 'CRYPTO', 8);
