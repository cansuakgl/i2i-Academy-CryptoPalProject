package com.nomisma.demo.trading.domain;

import java.util.UUID;

public record TradeAsset(
	UUID assetId,
	String symbol,
	String name,
	String assetType,
	int decimalPlaces,
	boolean tradeable
) {
}
