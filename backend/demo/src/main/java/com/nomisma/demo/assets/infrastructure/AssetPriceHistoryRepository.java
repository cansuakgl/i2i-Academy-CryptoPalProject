package com.nomisma.demo.assets.infrastructure;

import com.nomisma.demo.assets.MarketPriceSnapshot;
import com.nomisma.demo.assets.domain.AssetPriceTrendPoint;
import com.nomisma.demo.auth.infrastructure.DatabaseSessionContext;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AssetPriceHistoryRepository {

	private static final RowMapper<AssetPriceTrendPoint> ASSET_PRICE_TREND_ROW_MAPPER = (resultSet, rowNum) ->
		new AssetPriceTrendPoint(
			resultSet.getString("asset_symbol"),
			resultSet.getBigDecimal("price"),
			resultSet.getTimestamp("recorded_at").toInstant(),
			resultSet.getString("source")
		);

	private final NamedParameterJdbcTemplate jdbcTemplate;
	private final DatabaseSessionContext databaseSessionContext;

	public AssetPriceHistoryRepository(
		NamedParameterJdbcTemplate jdbcTemplate,
		DatabaseSessionContext databaseSessionContext
	) {
		this.jdbcTemplate = jdbcTemplate;
		this.databaseSessionContext = databaseSessionContext;
	}

	public void recordPriceSnapshots(List<MarketPriceSnapshot> snapshots, String source) {
		databaseSessionContext.runAsAdmin(() -> {
			UUID usdAssetId = findUsdAssetId();

			for (MarketPriceSnapshot snapshot : snapshots) {
				UUID assetId = findAssetIdBySymbol(snapshot.symbol());
				jdbcTemplate.update(
					"""
					INSERT INTO asset_price_history (
					    asset_id,
					    quote_asset_id,
					    price,
					    recorded_at,
					    source
					)
					VALUES (
					    :assetId,
					    :quoteAssetId,
					    :price,
					    :recordedAt,
					    :source
					)
					""",
					new MapSqlParameterSource()
						.addValue("assetId", assetId)
						.addValue("quoteAssetId", usdAssetId)
						.addValue("price", snapshot.priceUsd())
						.addValue("recordedAt", Timestamp.from(snapshot.lastUpdatedAt()))
						.addValue("source", source)
				);
			}

			return null;
		});
	}

	public Map<String, List<AssetPriceTrendPoint>> findRecentUsdTrendsBySymbols(List<String> assetSymbols, int limitPerAsset) {
		if (assetSymbols.isEmpty() || limitPerAsset < 1) {
			return Map.of();
		}

		return databaseSessionContext.runAsAdmin(() -> {
			Map<String, List<AssetPriceTrendPoint>> trendsBySymbol = new LinkedHashMap<>();
			for (String assetSymbol : assetSymbols) {
				List<AssetPriceTrendPoint> points = jdbcTemplate.query(
					"""
					SELECT asset.symbol AS asset_symbol,
					       history.price,
					       history.recorded_at,
					       history.source
					FROM asset_price_history history
					JOIN assets asset ON asset.id = history.asset_id
					JOIN assets quote_asset ON quote_asset.id = history.quote_asset_id
					WHERE upper(asset.symbol) = :assetSymbol
					  AND upper(quote_asset.symbol) = 'USD'
					ORDER BY history.recorded_at DESC
					LIMIT :limit
					""",
					new MapSqlParameterSource()
						.addValue("assetSymbol", assetSymbol)
						.addValue("limit", limitPerAsset),
					ASSET_PRICE_TREND_ROW_MAPPER
				);

				if (!points.isEmpty()) {
					trendsBySymbol.put(assetSymbol, points.reversed());
				}
			}
			return trendsBySymbol;
		});
	}

	private UUID findUsdAssetId() {
		return findAssetIdBySymbol("USD");
	}

	private UUID findAssetIdBySymbol(String symbol) {
		return jdbcTemplate.query(
			"""
			SELECT id
			FROM assets
			WHERE upper(symbol) = :symbol
			""",
			new MapSqlParameterSource("symbol", symbol),
			(resultSet, rowNum) -> resultSet.getObject("id", UUID.class)
		).stream().findFirst().orElseThrow(() -> new IllegalStateException("Required asset " + symbol + " does not exist."));
	}
}
