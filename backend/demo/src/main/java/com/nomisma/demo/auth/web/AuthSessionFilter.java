package com.nomisma.demo.auth.web;

import com.nomisma.demo.auth.application.AuthProperties;
import com.nomisma.demo.auth.domain.AuthSession;
import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.auth.infrastructure.AuthSessionStore;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.Optional;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class AuthSessionFilter extends OncePerRequestFilter {

	public static final String AUTHENTICATED_USER_REQUEST_ATTRIBUTE = "nomisma.authenticatedUser";

	private final AuthSessionStore authSessionStore;
	private final AuthProperties authProperties;

	public AuthSessionFilter(AuthSessionStore authSessionStore, AuthProperties authProperties) {
		this.authSessionStore = authSessionStore;
		this.authProperties = authProperties;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String path = request.getRequestURI();
		return path.startsWith("/swagger-ui")
			|| path.startsWith("/v3/api-docs")
			|| path.equals("/error")
			|| path.equals("/api/auth/register")
			|| path.equals("/api/auth/login")
			|| path.equals("/api/assets/latest")
			|| path.startsWith("/api/assets/latest/")
			|| path.startsWith("/api/assets/trends/")
			|| HttpMethod.OPTIONS.matches(request.getMethod());
	}

	@Override
	protected void doFilterInternal(
		HttpServletRequest request,
		HttpServletResponse response,
		FilterChain filterChain
	) throws ServletException, IOException {
		Optional<String> sessionToken = readSessionToken(request);
		if (sessionToken.isEmpty()) {
			respondUnauthorized(response);
			return;
		}

		Optional<AuthSession> session = authSessionStore.findBySessionId(sessionToken.get());
		if (session.isEmpty()) {
			respondUnauthorized(response);
			return;
		}

		AuthSession authenticatedSession = session.get();
		request.setAttribute(
			AUTHENTICATED_USER_REQUEST_ATTRIBUTE,
			new AuthenticatedUser(
				authenticatedSession.userId(),
				authenticatedSession.email(),
				authenticatedSession.displayName(),
				authenticatedSession.roles()
			)
		);

		filterChain.doFilter(request, response);
	}

	private Optional<String> readSessionToken(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return Optional.empty();
		}

		return Arrays.stream(cookies)
			.filter(cookie -> authProperties.sessionCookieName().equals(cookie.getName()))
			.map(Cookie::getValue)
			.findFirst();
	}

	private void respondUnauthorized(HttpServletResponse response) throws IOException {
		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		response.setContentType("application/json");
		response.getWriter().write("{\"code\":\"UNAUTHORIZED\",\"message\":\"Authentication is required to access this resource.\"}");
	}
}
