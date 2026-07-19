package com.nomisma.demo.trading.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nomisma.demo.assets.UsdAssetPricingService;
import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.trading.domain.ExecutedTrade;
import com.nomisma.demo.trading.domain.TradeAmountType;
import com.nomisma.demo.trading.domain.TradeAsset;
import com.nomisma.demo.trading.domain.TradeQuote;
import com.nomisma.demo.trading.domain.TradeSide;
import com.nomisma.demo.trading.infrastructure.TradingRepository;
import com.nomisma.demo.trading.web.CreateTradeQuoteRequest;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TradeServiceTests {

	@Mock
	private TradingRepository tradingRepository;

	@Mock
	private TradeQuoteStore tradeQuoteStore;

	@Mock
	private UsdAssetPricingService usdAssetPricingService;

	private TradeService tradeService;

	private AuthenticatedUser authenticatedUser;

	@BeforeEach
	void setUp() {
		tradeService = new TradeService(
			tradingRepository,
			tradeQuoteStore,
			usdAssetPricingService,
			new TradeProperties(Duration.ofSeconds(15), "trade:quote:")
		);
		authenticatedUser = new AuthenticatedUser(UUID.randomUUID(), "user@example.com", "Satoshi", List.of("USER"));
	}

	@Test
	void createQuoteSupportsUsdAmountInputs() {
		TradeAsset asset = new TradeAsset(UUID.randomUUID(), "BTC", "Bitcoin", "CRYPTO", 8, true);
		when(tradingRepository.findTradeableAssetBySymbol("BTC")).thenReturn(Optional.of(asset));
		when(usdAssetPricingService.requirePriceUsd("BTC")).thenReturn(new BigDecimal("100000"));

		TradeQuote quote = tradeService.createQuote(
			authenticatedUser,
			new CreateTradeQuoteRequest("BTC", TradeSide.BUY, TradeAmountType.USD_AMOUNT, new BigDecimal("250"))
		);

		assertThat(quote.assetQuantity()).isEqualByComparingTo("0.0025");
		assertThat(quote.quoteAmount()).isEqualByComparingTo("250");
		verify(tradeQuoteStore).save(quote);
	}

	@Test
	void executeQuoteDeletesStoredQuoteAfterSuccess() {
		UUID quoteId = UUID.randomUUID();
		TradeQuote quote = new TradeQuote(
			quoteId,
			authenticatedUser.userId(),
			TradeSide.BUY,
			TradeAmountType.CRYPTO_QUANTITY,
			"BTC",
			"USD",
			new BigDecimal("0.01"),
			new BigDecimal("0.01"),
			new BigDecimal("1000"),
			new BigDecimal("100000"),
			Instant.now(),
			Instant.now().plusSeconds(15)
		);
		ExecutedTrade executedTrade = new ExecutedTrade(UUID.randomUUID(), quote, Instant.now());

		when(tradeQuoteStore.findById(quoteId)).thenReturn(Optional.of(quote));
		when(tradingRepository.executeTrade(authenticatedUser.userId(), quote)).thenReturn(executedTrade);

		ExecutedTrade result = tradeService.executeQuote(authenticatedUser, quoteId);

		assertThat(result.tradeId()).isEqualTo(executedTrade.tradeId());
		verify(tradeQuoteStore).delete(quoteId);
	}

	@Test
	void executeQuoteRejectsQuotesFromAnotherUser() {
		UUID quoteId = UUID.randomUUID();
		TradeQuote quote = new TradeQuote(
			quoteId,
			UUID.randomUUID(),
			TradeSide.SELL,
			TradeAmountType.CRYPTO_QUANTITY,
			"ETH",
			"USD",
			new BigDecimal("1.5"),
			new BigDecimal("1.5"),
			new BigDecimal("3000"),
			new BigDecimal("2000"),
			Instant.now(),
			Instant.now().plusSeconds(15)
		);

		when(tradeQuoteStore.findById(quoteId)).thenReturn(Optional.of(quote));

		assertThatThrownBy(() -> tradeService.executeQuote(authenticatedUser, quoteId))
			.isInstanceOf(InvalidTradeQuoteException.class);

		verify(tradingRepository, never()).executeTrade(authenticatedUser.userId(), quote);
	}
}
