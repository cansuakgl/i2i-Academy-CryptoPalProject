package com.nomisma.demo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoApplicationTests {

	@Test
	void applicationIsMarkedAsSpringBootApplication() {
		assertTrue(DemoApplication.class.isAnnotationPresent(SpringBootApplication.class));
	}

	@Test
	void migrationsArePackagedOnTheClasspath() {
		URL migration = Thread.currentThread()
			.getContextClassLoader()
			.getResource("db/migration/V1__users_and_auth.sql");

		assertNotNull(migration);
	}

}
