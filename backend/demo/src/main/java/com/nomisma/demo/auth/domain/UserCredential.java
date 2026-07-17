package com.nomisma.demo.auth.domain;

import java.util.UUID;

public record UserCredential(
	UUID userId,
	String email,
	String passwordHash,
	String displayName
) {
}
