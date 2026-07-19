package com.nomisma.demo.assets;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MarketDataRefreshScheduler {

	private final MarketDataRefreshService marketDataRefreshService;

	public MarketDataRefreshScheduler(MarketDataRefreshService marketDataRefreshService) {
		this.marketDataRefreshService = marketDataRefreshService;
	}

	@Scheduled(fixedDelayString = "${nomisma.market-data.refresh-interval-ms:15000}")
	public void refreshLatestPrices() {
		marketDataRefreshService.refreshLatestAssets();
	}
}
