package com.nomisma.demo.auth.application;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class AuthSessionCookieFactory {

	private final AuthProperties authProperties;

	public AuthSessionCookieFactory(AuthProperties authProperties) {
		this.authProperties = authProperties;
	}

	public void writeSessionCookie(HttpServletResponse response, String sessionToken) {
		ResponseCookie cookie = ResponseCookie.from(authProperties.sessionCookieName(), sessionToken)
			.httpOnly(true)
			.secure(authProperties.secureCookie())
			.sameSite("Lax")
			.path("/")
			.maxAge(authProperties.sessionTtl())
			.build();

		response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
	}

	public void clearSessionCookie(HttpServletResponse response) {
		ResponseCookie cookie = ResponseCookie.from(authProperties.sessionCookieName(), "")
			.httpOnly(true)
			.secure(authProperties.secureCookie())
			.sameSite("Lax")
			.path("/")
			.maxAge(Duration.ZERO)
			.build();

		response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
	}
}
