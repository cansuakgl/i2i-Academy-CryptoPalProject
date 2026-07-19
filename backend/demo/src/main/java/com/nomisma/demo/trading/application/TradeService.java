package com.nomisma.demo.trading.application;

import com.nomisma.demo.assets.UsdAssetPricingService;
import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.trading.domain.ExecutedTrade;
import com.nomisma.demo.trading.domain.TradeAmountType;
import com.nomisma.demo.trading.domain.TradeAsset;
import com.nomisma.demo.trading.domain.TradeHistoryItem;
import com.nomisma.demo.trading.domain.TradeQuote;
import com.nomisma.demo.trading.infrastructure.TradingRepository;
import com.nomisma.demo.trading.web.CreateTradeQuoteRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class TradeService {

	private static final String QUOTE_ASSET_SYMBOL = "USD";
	private static final int USD_SCALE = 2;
	private static final int MAX_DECIMAL_SCALE = 18;

	private final TradingRepository tradingRepository;
	private final TradeQuoteStore tradeQuoteStore;
	private final UsdAssetPricingService usdAssetPricingService;
	private final TradeProperties tradeProperties;

	public TradeService(
		TradingRepository tradingRepository,
		TradeQuoteStore tradeQuoteStore,
		UsdAssetPricingService usdAssetPricingService,
		TradeProperties tradeProperties
	) {
		this.tradingRepository = tradingRepository;
		this.tradeQuoteStore = tradeQuoteStore;
		this.usdAssetPricingService = usdAssetPricingService;
		this.tradeProperties = tradeProperties;
	}

	public TradeQuote createQuote(AuthenticatedUser authenticatedUser, CreateTradeQuoteRequest request) {
		validatePositiveAmount(request.amount());
		TradeAsset asset = tradingRepository.findTradeableAssetBySymbol(normalizeSymbol(request.assetSymbol()))
			.orElseThrow(() -> new UnsupportedTradeAssetException("This asset is not currently available for USD trading."));

		BigDecimal priceUsd = usdAssetPricingService.requirePriceUsd(asset.symbol());
		BigDecimal assetQuantity = resolveAssetQuantity(request.amountType(), request.amount(), priceUsd, asset.decimalPlaces());
		BigDecimal quoteAmount = resolveQuoteAmount(request.amountType(), request.amount(), assetQuantity, priceUsd);

		Instant createdAt = Instant.now();
		TradeQuote quote = new TradeQuote(
			UUID.randomUUID(),
			authenticatedUser.userId(),
			request.side(),
			request.amountType(),
			asset.symbol(),
			QUOTE_ASSET_SYMBOL,
			request.amount().stripTrailingZeros(),
			assetQuantity,
			quoteAmount,
			priceUsd,
			createdAt,
			createdAt.plus(tradeProperties.quoteTtl())
		);

		tradeQuoteStore.save(quote);
		return quote;
	}

	public ExecutedTrade executeQuote(AuthenticatedUser authenticatedUser, UUID quoteId) {
		TradeQuote quote = tradeQuoteStore.findById(quoteId)
			.orElseThrow(() -> new TradeQuoteNotFoundException("The trade quote was not found or has expired."));

		if (!quote.userId().equals(authenticatedUser.userId())) {
			throw new InvalidTradeQuoteException("This trade quote does not belong to the current user.");
		}

		if (quote.expiresAt().isBefore(Instant.now())) {
			tradeQuoteStore.delete(quote.quoteId());
			throw new TradeQuoteNotFoundException("The trade quote has expired.");
		}

		ExecutedTrade executedTrade = tradingRepository.executeTrade(authenticatedUser.userId(), quote);
		tradeQuoteStore.delete(quote.quoteId());
		return executedTrade;
	}

	public List<TradeHistoryItem> getTradeHistory(AuthenticatedUser authenticatedUser, int limit) {
		if (limit < 1 || limit > 100) {
			throw new InvalidTradeQuoteException("Trade history limit must be between 1 and 100.");
		}

		return tradingRepository.findTradeHistoryByUserId(authenticatedUser.userId(), limit);
	}

	private String normalizeSymbol(String symbol) {
		return symbol.trim().toUpperCase(Locale.ROOT);
	}

	private void validatePositiveAmount(BigDecimal amount) {
		if (amount == null || amount.signum() <= 0) {
			throw new InvalidTradeQuoteException("Trade amount must be greater than zero.");
		}
	}

	private BigDecimal resolveAssetQuantity(
		TradeAmountType amountType,
		BigDecimal amount,
		BigDecimal priceUsd,
		int assetScale
	) {
		if (amountType == TradeAmountType.CRYPTO_QUANTITY) {
			return amount.setScale(assetScale, RoundingMode.HALF_UP).stripTrailingZeros();
		}

		return amount.divide(priceUsd, Math.min(Math.max(assetScale, USD_SCALE), MAX_DECIMAL_SCALE), RoundingMode.HALF_UP)
			.stripTrailingZeros();
	}

	private BigDecimal resolveQuoteAmount(
		TradeAmountType amountType,
		BigDecimal amount,
		BigDecimal assetQuantity,
		BigDecimal priceUsd
	) {
		if (amountType == TradeAmountType.USD_AMOUNT) {
			return amount.setScale(USD_SCALE, RoundingMode.HALF_UP).stripTrailingZeros();
		}

		return assetQuantity.multiply(priceUsd)
			.setScale(USD_SCALE, RoundingMode.HALF_UP)
			.stripTrailingZeros();
	}
}
