package com.nomisma.demo.assets;

import java.util.Map;

public interface MarketDataProvider {

	Map<String, MarketPriceSnapshot> fetchLatestPrices();
}
