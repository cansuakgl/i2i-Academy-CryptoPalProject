package com.nomisma.demo.auth.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
public class StartingBalanceGenerator {

	private static final BigDecimal MINIMUM = new BigDecimal("1000.00");
	private static final BigDecimal RANGE = new BigDecimal("4000.00");

	private final SecureRandom secureRandom = new SecureRandom();

	public BigDecimal generate() {
		BigDecimal offset = RANGE.multiply(BigDecimal.valueOf(secureRandom.nextDouble()))
			.setScale(2, RoundingMode.DOWN);
		return MINIMUM.add(offset).setScale(2, RoundingMode.DOWN);
	}
}
