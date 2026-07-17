package com.nomisma.demo.auth.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class StartingBalanceGeneratorTests {

	private final StartingBalanceGenerator startingBalanceGenerator = new StartingBalanceGenerator();

	@Test
	void generatedBalanceStaysWithinUsdRange() {
		for (int index = 0; index < 100; index++) {
			BigDecimal generated = startingBalanceGenerator.generate();

			assertThat(generated).isGreaterThanOrEqualTo(new BigDecimal("1000.00"));
			assertThat(generated).isLessThanOrEqualTo(new BigDecimal("5000.00"));
			assertThat(generated.scale()).isEqualTo(2);
		}
	}
}
