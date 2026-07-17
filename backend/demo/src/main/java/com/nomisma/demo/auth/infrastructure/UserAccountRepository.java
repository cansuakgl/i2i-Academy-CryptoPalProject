package com.nomisma.demo.auth.infrastructure;

import com.nomisma.demo.auth.domain.UserAccount;
import com.nomisma.demo.auth.domain.UserCredential;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class UserAccountRepository {

	private static final RowMapper<UserCredential> USER_CREDENTIAL_ROW_MAPPER = (resultSet, rowNum) ->
		new UserCredential(
			resultSet.getObject("user_id", UUID.class),
			resultSet.getString("email"),
			resultSet.getString("password_hash"),
			resultSet.getString("display_name")
		);

	private static final RowMapper<UserAccount> USER_ACCOUNT_ROW_MAPPER = (resultSet, rowNum) ->
		new UserAccount(
			resultSet.getObject("user_id", UUID.class),
			resultSet.getString("email"),
			resultSet.getString("display_name"),
			List.of(resultSet.getString("role_name"))
		);

	private final NamedParameterJdbcTemplate jdbcTemplate;
	private final DatabaseSessionContext databaseSessionContext;

	public UserAccountRepository(
		NamedParameterJdbcTemplate jdbcTemplate,
		DatabaseSessionContext databaseSessionContext
	) {
		this.jdbcTemplate = jdbcTemplate;
		this.databaseSessionContext = databaseSessionContext;
	}

	public boolean existsByEmail(String email) {
		return databaseSessionContext.runAsAdmin(() -> {
			Integer count = jdbcTemplate.queryForObject(
				"""
				SELECT COUNT(*)
				FROM users
				WHERE lower(email) = :email
				  AND deleted_at IS NULL
				""",
				new MapSqlParameterSource("email", email),
				Integer.class
			);

			return count != null && count > 0;
		});
	}

	@Transactional
	public void createUser(
		UUID userId,
		String email,
		String displayName,
		String passwordHash,
		BigDecimal startingUsdBalance
	) {
		databaseSessionContext.runAsUser(userId, List.of("USER"), () -> {
			MapSqlParameterSource userParameters = new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("email", email);

			jdbcTemplate.update(
				"""
				INSERT INTO users (id, email, role_id)
				VALUES (:userId, :email, 1)
				""",
				userParameters
			);

			jdbcTemplate.update(
				"""
				INSERT INTO user_credentials (user_id, password_hash)
				VALUES (:userId, :passwordHash)
				""",
				userParameters.addValue("passwordHash", passwordHash)
			);

			jdbcTemplate.update(
				"""
				INSERT INTO user_profiles (user_id, display_name)
				VALUES (:userId, :displayName)
				""",
				userParameters.addValue("displayName", displayName)
			);

			UUID usdAssetId = findUsdAssetId();
			jdbcTemplate.update(
				"""
				INSERT INTO wallets (user_id, asset_id, available_balance)
				VALUES (:userId, :assetId, :availableBalance)
				""",
				new MapSqlParameterSource()
					.addValue("userId", userId)
					.addValue("assetId", usdAssetId)
					.addValue("availableBalance", startingUsdBalance)
			);

			return null;
		});
	}

	public Optional<UserCredential> findCredentialByEmail(String email) {
		return databaseSessionContext.runAsAdmin(() ->
			jdbcTemplate.query(
				"""
				SELECT u.id AS user_id,
				       u.email,
				       credential.password_hash,
				       profile.display_name
				FROM users u
				JOIN user_credentials credential ON credential.user_id = u.id
				LEFT JOIN user_profiles profile ON profile.user_id = u.id
				WHERE lower(u.email) = :email
				  AND u.deleted_at IS NULL
				  AND credential.deleted_at IS NULL
				""",
				new MapSqlParameterSource("email", email),
				USER_CREDENTIAL_ROW_MAPPER
			).stream().findFirst()
		);
	}

	public Optional<UserAccount> findUserAccountById(UUID userId) {
		return databaseSessionContext.runAsUser(userId, List.of("USER"), () ->
			jdbcTemplate.query(
				"""
				SELECT u.id AS user_id,
				       u.email,
				       profile.display_name,
				       role.name AS role_name
				FROM users u
				JOIN roles role ON role.id = u.role_id
				LEFT JOIN user_profiles profile ON profile.user_id = u.id
				WHERE u.id = :userId
				  AND u.deleted_at IS NULL
				""",
				new MapSqlParameterSource("userId", userId),
				USER_ACCOUNT_ROW_MAPPER
			).stream().findFirst()
		);
	}

	private UUID findUsdAssetId() {
		return jdbcTemplate.query(
			"""
			SELECT id
			FROM assets
			WHERE upper(symbol) = 'USD'
			""",
			new MapSqlParameterSource(),
			(resultSet, rowNum) -> resultSet.getObject("id", UUID.class)
		).stream().findFirst().orElseThrow(() -> new IllegalStateException("USD asset is required for registration."));
	}
}
