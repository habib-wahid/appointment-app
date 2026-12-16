package com.salon.appointment_api.identity.web;

import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.Nullable;

/** Body of {@code POST /api/admin/session}. {@code rememberMe} may be omitted (= false). */
public record LoginRequest(@NotBlank String phone, @NotBlank String password, @Nullable Boolean rememberMe) {

	boolean keepLoggedIn() {
		return Boolean.TRUE.equals(rememberMe);
	}

}
