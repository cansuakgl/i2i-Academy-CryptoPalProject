package com.nomisma.demo.auth.web;

public record LoginResult(
	String sessionToken,
	LoginResponse response
) {
}
