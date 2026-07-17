package com.nomisma.demo.auth.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nomisma.auth")
public record AuthProperties(
	String sessionCookieName,
	Duration sessionTtl,
	boolean secureCookie
) {
}
