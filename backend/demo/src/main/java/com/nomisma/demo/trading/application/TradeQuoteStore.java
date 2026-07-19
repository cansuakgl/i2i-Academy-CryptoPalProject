package com.nomisma.demo.trading.application;

import com.nomisma.demo.trading.domain.TradeQuote;
import java.util.Optional;
import java.util.UUID;

public interface TradeQuoteStore {

	void save(TradeQuote quote);

	Optional<TradeQuote> findById(UUID quoteId);

	void delete(UUID quoteId);
}
