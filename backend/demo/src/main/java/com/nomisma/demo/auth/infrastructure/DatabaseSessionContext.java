package com.nomisma.demo.auth.infrastructure;

import java.util.List;
import java.util.function.Supplier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class DatabaseSessionContext {

	private final JdbcTemplate jdbcTemplate;
	private final TransactionTemplate transactionTemplate;

	public DatabaseSessionContext(JdbcTemplate jdbcTemplate, TransactionTemplate transactionTemplate) {
		this.jdbcTemplate = jdbcTemplate;
		this.transactionTemplate = transactionTemplate;
	}

	public <T> T runAsAdmin(Supplier<T> action) {
		return transactionTemplate.execute(status -> {
			applyUserContext("", List.of("ADMIN"));
			return action.get();
		});
	}

	public <T> T runAsUser(java.util.UUID userId, List<String> roles, Supplier<T> action) {
		return transactionTemplate.execute(status -> {
			applyUserContext(userId.toString(), roles);
			return action.get();
		});
	}

	private void applyUserContext(String userId, List<String> roles) {
		jdbcTemplate.queryForObject("SELECT set_config('app.current_user_id', ?, true)", String.class, userId);
		jdbcTemplate.queryForObject("SELECT set_config('app.current_user_roles', ?, true)", String.class, String.join(",", roles));
	}
}
