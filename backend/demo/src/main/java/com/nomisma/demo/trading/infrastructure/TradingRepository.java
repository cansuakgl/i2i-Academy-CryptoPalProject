package com.nomisma.demo.trading.infrastructure;

import com.nomisma.demo.auth.infrastructure.DatabaseSessionContext;
import com.nomisma.demo.trading.application.InsufficientFundsException;
import com.nomisma.demo.trading.domain.ExecutedTrade;
import com.nomisma.demo.trading.domain.TradeAsset;
import com.nomisma.demo.trading.domain.TradeHistoryItem;
import com.nomisma.demo.trading.domain.TradeQuote;
import com.nomisma.demo.trading.domain.TradeSide;
import com.nomisma.demo.trading.domain.WalletSnapshot;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class TradingRepository {

	private static final RowMapper<TradeAsset> TRADE_ASSET_ROW_MAPPER = (resultSet, rowNum) ->
		new TradeAsset(
			resultSet.getObject("id", UUID.class),
			resultSet.getString("symbol"),
			resultSet.getString("name"),
			resultSet.getString("asset_type"),
			resultSet.getInt("decimal_places"),
			resultSet.getBoolean("is_tradeable")
		);

	private static final RowMapper<WalletSnapshot> WALLET_ROW_MAPPER = (resultSet, rowNum) ->
		new WalletSnapshot(
			resultSet.getObject("asset_id", UUID.class),
			resultSet.getString("symbol"),
			resultSet.getString("name"),
			resultSet.getString("asset_type"),
			resultSet.getInt("decimal_places"),
			resultSet.getBigDecimal("available_balance"),
			resultSet.getBigDecimal("locked_balance")
		);

	private static final RowMapper<TradeHistoryItem> TRADE_HISTORY_ROW_MAPPER = (resultSet, rowNum) ->
		new TradeHistoryItem(
			resultSet.getObject("trade_id", UUID.class),
			TradeSide.valueOf(resultSet.getString("side")),
			resultSet.getString("asset_symbol"),
			resultSet.getString("quote_asset_symbol"),
			resultSet.getBigDecimal("quantity"),
			resultSet.getBigDecimal("execution_price"),
			resultSet.getBigDecimal("gross_amount"),
			resultSet.getTimestamp("executed_at").toInstant()
		);

	private final NamedParameterJdbcTemplate jdbcTemplate;
	private final DatabaseSessionContext databaseSessionContext;

	public TradingRepository(
		NamedParameterJdbcTemplate jdbcTemplate,
		DatabaseSessionContext databaseSessionContext
	) {
		this.jdbcTemplate = jdbcTemplate;
		this.databaseSessionContext = databaseSessionContext;
	}

	public Optional<TradeAsset> findTradeableAssetBySymbol(String symbol) {
		return databaseSessionContext.runAsAdmin(() ->
			jdbcTemplate.query(
				"""
				SELECT id, symbol, name, asset_type, decimal_places, is_tradeable
				FROM assets
				WHERE upper(symbol) = :symbol
				  AND upper(symbol) <> 'USD'
				  AND is_tradeable = true
				""",
				new MapSqlParameterSource("symbol", symbol),
				TRADE_ASSET_ROW_MAPPER
			).stream().findFirst()
		);
	}

	public List<WalletSnapshot> findWalletsByUserId(UUID userId) {
		return databaseSessionContext.runAsUser(userId, List.of("USER"), () ->
			jdbcTemplate.query(
				"""
				SELECT wallet.asset_id,
				       asset.symbol,
				       asset.name,
				       asset.asset_type,
				       asset.decimal_places,
				       wallet.available_balance,
				       wallet.locked_balance
				FROM wallets wallet
				JOIN assets asset ON asset.id = wallet.asset_id
				WHERE wallet.user_id = :userId
				ORDER BY asset.symbol
				""",
				new MapSqlParameterSource("userId", userId),
				WALLET_ROW_MAPPER
			)
		);
	}

	public List<TradeHistoryItem> findTradeHistoryByUserId(UUID userId, int limit) {
		return databaseSessionContext.runAsUser(userId, List.of("USER"), () ->
			jdbcTemplate.query(
				"""
				SELECT trade.id AS trade_id,
				       trade.side,
				       asset.symbol AS asset_symbol,
				       quote_asset.symbol AS quote_asset_symbol,
				       trade.quantity,
				       trade.execution_price,
				       trade.gross_amount,
				       trade.executed_at
				FROM trades trade
				JOIN assets asset ON asset.id = trade.asset_id
				JOIN assets quote_asset ON quote_asset.id = trade.quote_asset_id
				WHERE trade.user_id = :userId
				ORDER BY trade.executed_at DESC
				LIMIT :limit
				""",
				new MapSqlParameterSource()
					.addValue("userId", userId)
					.addValue("limit", limit),
				TRADE_HISTORY_ROW_MAPPER
			)
		);
	}

	@Transactional
	public ExecutedTrade executeTrade(UUID userId, TradeQuote quote) {
		return databaseSessionContext.runAsUser(userId, List.of("USER"), () -> {
			TradeAsset baseAsset = requireAsset(quote.assetSymbol());
			TradeAsset usdAsset = requireAsset("USD");

			if (quote.side() == TradeSide.BUY) {
				debitWallet(userId, usdAsset.assetId(), quote.quoteAmount(), "Insufficient USD funds to complete this trade.");
				ensureWalletExists(userId, baseAsset.assetId());
				creditWallet(userId, baseAsset.assetId(), quote.assetQuantity());
			} else {
				debitWallet(
					userId,
					baseAsset.assetId(),
					quote.assetQuantity(),
					"Insufficient " + baseAsset.symbol() + " balance to complete this trade."
				);
				ensureWalletExists(userId, usdAsset.assetId());
				creditWallet(userId, usdAsset.assetId(), quote.quoteAmount());
			}

			UUID tradeId = UUID.randomUUID();
			Timestamp executedAt = Timestamp.from(java.time.Instant.now());

			jdbcTemplate.update(
				"""
				INSERT INTO trades (
				    id,
				    user_id,
				    asset_id,
				    quote_asset_id,
				    side,
				    quantity,
				    execution_price,
				    gross_amount,
				    executed_at
				)
				VALUES (
				    :tradeId,
				    :userId,
				    :assetId,
				    :quoteAssetId,
				    :side,
				    :quantity,
				    :executionPrice,
				    :grossAmount,
				    :executedAt
				)
				""",
				new MapSqlParameterSource()
					.addValue("tradeId", tradeId)
					.addValue("userId", userId)
					.addValue("assetId", baseAsset.assetId())
					.addValue("quoteAssetId", usdAsset.assetId())
					.addValue("side", quote.side().name())
					.addValue("quantity", quote.assetQuantity())
					.addValue("executionPrice", quote.executionPrice())
					.addValue("grossAmount", quote.quoteAmount())
					.addValue("executedAt", executedAt)
			);

			return new ExecutedTrade(tradeId, quote, executedAt.toInstant());
		});
	}

	private TradeAsset requireAsset(String symbol) {
		return jdbcTemplate.query(
			"""
			SELECT id, symbol, name, asset_type, decimal_places, is_tradeable
			FROM assets
			WHERE upper(symbol) = :symbol
			""",
			new MapSqlParameterSource("symbol", symbol),
			TRADE_ASSET_ROW_MAPPER
		).stream().findFirst().orElseThrow(() -> new IllegalStateException("Required asset " + symbol + " does not exist."));
	}

	private void ensureWalletExists(UUID userId, UUID assetId) {
		jdbcTemplate.update(
			"""
			INSERT INTO wallets (user_id, asset_id, available_balance, locked_balance)
			VALUES (:userId, :assetId, 0, 0)
			ON CONFLICT (user_id, asset_id) DO NOTHING
			""",
			new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("assetId", assetId)
		);
	}

	private void creditWallet(UUID userId, UUID assetId, BigDecimal amount) {
		jdbcTemplate.update(
			"""
			UPDATE wallets
			SET available_balance = available_balance + :amount
			WHERE user_id = :userId
			  AND asset_id = :assetId
			""",
			new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("assetId", assetId)
				.addValue("amount", amount)
		);
	}

	private void debitWallet(UUID userId, UUID assetId, BigDecimal amount, String insufficientFundsMessage) {
		int updatedRows = jdbcTemplate.update(
			"""
			UPDATE wallets
			SET available_balance = available_balance - :amount
			WHERE user_id = :userId
			  AND asset_id = :assetId
			  AND available_balance >= :amount
			""",
			new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("assetId", assetId)
				.addValue("amount", amount)
		);

		if (updatedRows == 0) {
			throw new InsufficientFundsException(insufficientFundsMessage);
		}
	}
}
