package com.nomisma.demo.auth.application;

public class EmailAlreadyRegisteredException extends RuntimeException {

	public EmailAlreadyRegisteredException(String message) {
		super(message);
	}
}
