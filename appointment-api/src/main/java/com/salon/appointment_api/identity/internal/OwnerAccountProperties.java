package com.salon.appointment_api.identity.internal;

import org.jspecify.annotations.Nullable;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The single owner account until the database exists (backlog 0.1, ADR 0004).
 * Bound from {@code SALON_OWNER_PHONE} and {@code SALON_OWNER_PASSWORD_HASH} (BCrypt).
 * When either is missing, every login fails.
 */
@ConfigurationProperties("salon.owner")
public record OwnerAccountProperties(@Nullable String phone, @Nullable String passwordHash) {

	boolean isConfigured() {
		return phone != null && !phone.isBlank() && passwordHash != null && !passwordHash.isBlank();
	}

}
