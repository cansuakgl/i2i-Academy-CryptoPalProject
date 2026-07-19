package com.nomisma.demo.llm.application;

public class ChatSessionNotFoundException extends RuntimeException {

	public ChatSessionNotFoundException(String message) {
		super(message);
	}
}
