package com.nomisma.demo.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nomisma.demo.auth.domain.UserCredential;
import com.nomisma.demo.auth.infrastructure.AuthSessionStore;
import com.nomisma.demo.auth.infrastructure.UserAccountRepository;
import com.nomisma.demo.auth.web.LoginRequest;
import com.nomisma.demo.auth.web.LoginResult;
import com.nomisma.demo.auth.web.RegisterRequest;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTests {

	@Mock
	private UserAccountRepository userAccountRepository;

	@Mock
	private AuthSessionStore authSessionStore;

	@Mock
	private StartingBalanceGenerator startingBalanceGenerator;

	@Mock
	private SessionTokenGenerator sessionTokenGenerator;

	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	private AuthService authService;

	@BeforeEach
	void setUp() {
		authService = new AuthService(
			userAccountRepository,
			authSessionStore,
			startingBalanceGenerator,
			sessionTokenGenerator,
			passwordEncoder,
			new AuthProperties("nomisma_session", Duration.ofDays(7), false)
		);
	}

	@Test
	void registerCreatesUserWithRandomizedUsdBalance() {
		when(userAccountRepository.existsByEmail("user@example.com")).thenReturn(false);
		when(startingBalanceGenerator.generate()).thenReturn(new BigDecimal("2488.42"));
		when(sessionTokenGenerator.generate()).thenReturn("generated-session-token");

		var response = authService.register(new RegisterRequest("user@example.com", "password123", "Satoshi"));

		assertThat(response.sessionToken()).isEqualTo("generated-session-token");
		assertThat(response.response().email()).isEqualTo("user@example.com");
		assertThat(response.response().displayName()).isEqualTo("Satoshi");
		assertThat(response.response().startingBalance()).isEqualByComparingTo("2488.42");
		assertThat(response.response().balanceAssetSymbol()).isEqualTo("USD");
		assertThat(response.response().user().email()).isEqualTo("user@example.com");
		verify(userAccountRepository).createUser(
			any(UUID.class),
			eq("user@example.com"),
			eq("Satoshi"),
			any(String.class),
			eq(new BigDecimal("2488.42"))
		);
		verify(authSessionStore).save(any());
	}

	@Test
	void loginCreatesRedisBackedSessionToken() {
		String rawPassword = "password123";
		String passwordHash = passwordEncoder.encode(rawPassword);
		UserCredential credential = new UserCredential(
			UUID.randomUUID(),
			"user@example.com",
			passwordHash,
			"Satoshi"
		);

		when(userAccountRepository.findCredentialByEmail("user@example.com")).thenReturn(Optional.of(credential));
		when(sessionTokenGenerator.generate()).thenReturn("generated-session-token");

		LoginResult result = authService.login(new LoginRequest("user@example.com", rawPassword));

		assertThat(result.sessionToken()).isEqualTo("generated-session-token");
		assertThat(result.response().user().email()).isEqualTo("user@example.com");
		verify(authSessionStore).save(any());
	}

	@Test
	void loginRejectsInvalidCredentials() {
		when(userAccountRepository.findCredentialByEmail("user@example.com")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> authService.login(new LoginRequest("user@example.com", "wrong-password")))
			.isInstanceOf(AuthenticationException.class);

		verify(authSessionStore, never()).save(any());
	}
}
