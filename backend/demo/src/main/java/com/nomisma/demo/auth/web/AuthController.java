package com.nomisma.demo.auth.web;

import com.nomisma.demo.auth.application.AuthService;
import com.nomisma.demo.auth.application.AuthProperties;
import com.nomisma.demo.auth.application.AuthSessionCookieFactory;
import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.auth.domain.UserAccount;
import com.nomisma.demo.auth.infrastructure.AuthSessionStore;
import com.nomisma.demo.common.api.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Arrays;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class AuthController {

	private final AuthService authService;
	private final AuthProperties authProperties;
	private final AuthSessionCookieFactory authSessionCookieFactory;
	private final AuthSessionStore authSessionStore;

	public AuthController(
		AuthService authService,
		AuthProperties authProperties,
		AuthSessionCookieFactory authSessionCookieFactory,
		AuthSessionStore authSessionStore
	) {
		this.authService = authService;
		this.authProperties = authProperties;
		this.authSessionCookieFactory = authSessionCookieFactory;
		this.authSessionStore = authSessionStore;
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Register a new user account.")
	@ApiResponse(responseCode = "201", description = "User created.")
	@ApiResponse(
		responseCode = "409",
		description = "Email already exists.",
		content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
	)
	public RegisterResponse register(@Valid @RequestBody RegisterRequest request, HttpServletResponse response) {
		RegisterResult registerResult = authService.register(request);
		authSessionCookieFactory.writeSessionCookie(response, registerResult.sessionToken());
		return registerResult.response();
	}

	@PostMapping("/login")
	@Operation(summary = "Authenticate a user and start a Redis-backed session.")
	@ApiResponse(responseCode = "200", description = "Login successful.")
	@ApiResponse(
		responseCode = "401",
		description = "Invalid credentials.",
		content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
	)
	public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
		LoginResult loginResult = authService.login(request);
		authSessionCookieFactory.writeSessionCookie(response, loginResult.sessionToken());
		return loginResult.response();
	}

	@GetMapping("/me")
	@SecurityRequirement(name = "sessionCookieAuth")
	@Operation(summary = "Return the authenticated user from the current Redis-backed session.")
	@ApiResponse(responseCode = "200", description = "Authenticated user returned.")
	@ApiResponse(
		responseCode = "401",
		description = "Authentication required.",
		content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
	)
	public MeResponse me(@CurrentAuthenticatedUser AuthenticatedUser authenticatedUser) {
		UserAccount account = authService.getCurrentUser(authenticatedUser.userId());
		return new MeResponse(
			new AuthenticatedUser(account.userId(), account.email(), account.displayName(), account.roles())
		);
	}

	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@SecurityRequirement(name = "sessionCookieAuth")
	@Operation(summary = "End the current Redis-backed session and clear the auth cookie.")
	@ApiResponse(responseCode = "204", description = "Logout successful.")
	@ApiResponse(
		responseCode = "401",
		description = "Authentication required.",
		content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
	)
	public void logout(HttpServletRequest request, HttpServletResponse response) {
		readSessionToken(request).ifPresent(authSessionStore::deleteBySessionId);
		authSessionCookieFactory.clearSessionCookie(response);
	}

	private java.util.Optional<String> readSessionToken(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return java.util.Optional.empty();
		}

		return Arrays.stream(cookies)
			.filter(cookie -> authProperties.sessionCookieName().equals(cookie.getName()))
			.map(Cookie::getValue)
			.findFirst();
	}
}
