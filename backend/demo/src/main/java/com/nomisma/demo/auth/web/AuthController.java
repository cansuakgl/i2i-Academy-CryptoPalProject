package com.nomisma.demo.auth.web;

import com.nomisma.demo.auth.application.AuthService;
import com.nomisma.demo.auth.application.AuthSessionCookieFactory;
import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.auth.domain.UserAccount;
import com.nomisma.demo.common.api.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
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
	private final AuthSessionCookieFactory authSessionCookieFactory;

	public AuthController(AuthService authService, AuthSessionCookieFactory authSessionCookieFactory) {
		this.authService = authService;
		this.authSessionCookieFactory = authSessionCookieFactory;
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
	public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
		return authService.register(request);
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
}
