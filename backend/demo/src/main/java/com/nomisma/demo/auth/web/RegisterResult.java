package com.nomisma.demo.auth.web;

public record RegisterResult(
	String sessionToken,
	RegisterResponse response
) {
}
