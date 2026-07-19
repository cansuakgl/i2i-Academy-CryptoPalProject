package com.nomisma.demo.trading.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record WalletSnapshot(
	UUID assetId,
	String assetSymbol,
	String assetName,
	String assetType,
	int decimalPlaces,
	BigDecimal availableBalance,
	BigDecimal lockedBalance
) {
}
