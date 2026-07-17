package com.nomisma.demo.auth.web;

import com.nomisma.demo.auth.domain.AuthenticatedUser;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Authenticated user profile.")
public record MeResponse(AuthenticatedUser user) {
}
