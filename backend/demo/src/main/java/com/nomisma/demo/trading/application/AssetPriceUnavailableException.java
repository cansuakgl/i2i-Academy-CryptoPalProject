package com.nomisma.demo.trading.application;

public class AssetPriceUnavailableException extends RuntimeException {

	public AssetPriceUnavailableException(String message) {
		super(message);
	}
}
