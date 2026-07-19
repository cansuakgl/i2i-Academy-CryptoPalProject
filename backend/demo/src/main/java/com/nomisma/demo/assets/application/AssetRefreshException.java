package com.nomisma.demo.assets.application;

public class AssetRefreshException extends RuntimeException {

	public AssetRefreshException(String message) {
		super(message);
	}

	public AssetRefreshException(String message, Throwable cause) {
		super(message, cause);
	}
}
