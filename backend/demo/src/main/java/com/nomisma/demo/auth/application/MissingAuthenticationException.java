package com.nomisma.demo.auth.application;

public class MissingAuthenticationException extends RuntimeException {

	public MissingAuthenticationException(String message) {
		super(message);
	}
}
