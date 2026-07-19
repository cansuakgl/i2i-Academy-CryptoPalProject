package com.nomisma.demo.llm.application;

public class InvalidChatMessageException extends RuntimeException {

	public InvalidChatMessageException(String message) {
		super(message);
	}
}
