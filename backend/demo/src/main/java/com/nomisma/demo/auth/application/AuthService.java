package com.nomisma.demo.auth.application;

import com.nomisma.demo.auth.domain.AuthSession;
import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.auth.domain.UserAccount;
import com.nomisma.demo.auth.domain.UserCredential;
import com.nomisma.demo.auth.infrastructure.AuthSessionStore;
import com.nomisma.demo.auth.infrastructure.UserAccountRepository;
import com.nomisma.demo.auth.web.LoginRequest;
import com.nomisma.demo.auth.web.LoginResult;
import com.nomisma.demo.auth.web.LoginResponse;
import com.nomisma.demo.auth.web.RegisterRequest;
import com.nomisma.demo.auth.web.RegisterResult;
import com.nomisma.demo.auth.web.RegisterResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private static final List<String> DEFAULT_ROLES = List.of("USER");

	private final UserAccountRepository userAccountRepository;
	private final AuthSessionStore authSessionStore;
	private final StartingBalanceGenerator startingBalanceGenerator;
	private final SessionTokenGenerator sessionTokenGenerator;
	private final BCryptPasswordEncoder passwordEncoder;
	private final AuthProperties authProperties;

	public AuthService(
		UserAccountRepository userAccountRepository,
		AuthSessionStore authSessionStore,
		StartingBalanceGenerator startingBalanceGenerator,
		SessionTokenGenerator sessionTokenGenerator,
		BCryptPasswordEncoder passwordEncoder,
		AuthProperties authProperties
	) {
		this.userAccountRepository = userAccountRepository;
		this.authSessionStore = authSessionStore;
		this.startingBalanceGenerator = startingBalanceGenerator;
		this.sessionTokenGenerator = sessionTokenGenerator;
		this.passwordEncoder = passwordEncoder;
		this.authProperties = authProperties;
	}

	@Transactional
	public RegisterResult register(RegisterRequest request) {
		String normalizedEmail = normalizeEmail(request.email());
		if (userAccountRepository.existsByEmail(normalizedEmail)) {
			throw new EmailAlreadyRegisteredException("An account with that email already exists.");
		}

		UUID userId = UUID.randomUUID();
		BigDecimal startingBalance = startingBalanceGenerator.generate();

		userAccountRepository.createUser(
			userId,
			normalizedEmail,
			request.displayName().trim(),
			passwordEncoder.encode(request.password()),
			startingBalance
		);

		AuthenticatedUser authenticatedUser = new AuthenticatedUser(
			userId,
			normalizedEmail,
			request.displayName().trim(),
			DEFAULT_ROLES
		);

		AuthSession session = createSession(authenticatedUser);

		return new RegisterResult(
			session.sessionId(),
			new RegisterResponse(
				userId,
				normalizedEmail,
				request.displayName().trim(),
				authenticatedUser,
				session.expiresAt(),
				startingBalance,
				"USD"
			)
		);
	}

	public LoginResult login(LoginRequest request) {
		String normalizedEmail = normalizeEmail(request.email());
		UserCredential credential = userAccountRepository.findCredentialByEmail(normalizedEmail)
			.orElseThrow(() -> new AuthenticationException("Invalid email or password."));

		if (!passwordEncoder.matches(request.password(), credential.passwordHash())) {
			throw new AuthenticationException("Invalid email or password.");
		}

		AuthenticatedUser authenticatedUser = new AuthenticatedUser(
			credential.userId(),
			credential.email(),
			credential.displayName(),
			DEFAULT_ROLES
		);

		AuthSession session = createSession(authenticatedUser);

		return new LoginResult(
			session.sessionId(),
			new LoginResponse(
				authenticatedUser,
				session.expiresAt()
			)
		);
	}

	public UserAccount getCurrentUser(UUID userId) {
		return userAccountRepository.findUserAccountById(userId)
			.orElseThrow(() -> new MissingAuthenticationException("Authentication is required to access this resource."));
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private AuthSession createSession(AuthenticatedUser authenticatedUser) {
		Instant createdAt = Instant.now();
		Instant expiresAt = createdAt.plus(authProperties.sessionTtl());
		String sessionToken = sessionTokenGenerator.generate();
		AuthSession session = new AuthSession(
			sessionToken,
			authenticatedUser.userId(),
			authenticatedUser.email(),
			authenticatedUser.displayName(),
			authenticatedUser.roles(),
			createdAt,
			expiresAt
		);

		authSessionStore.save(session);
		return session;
	}
}
