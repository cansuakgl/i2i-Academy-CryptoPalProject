package com.nomisma.demo.auth.domain;

import java.util.List;
import java.util.UUID;

public record UserAccount(
	UUID userId,
	String email,
	String displayName,
	List<String> roles
) {
}
