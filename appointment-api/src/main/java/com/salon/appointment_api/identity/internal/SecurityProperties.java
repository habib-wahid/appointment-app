package com.salon.appointment_api.identity.internal;

import java.time.Duration;

import org.jspecify.annotations.Nullable;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Login security settings.
 *
 * @param rememberMeKey secret that signs remember-me cookies ({@code SALON_SECURITY_REMEMBER_ME_KEY});
 * when missing, a random key is used and remember-me cookies stop working after a restart
 * @param rememberMeValidity how long "Keep me logged in" lasts
 * @param maxFailuresPerPhone failed logins allowed per phone number within {@code failureWindow}
 * @param maxFailuresPerIp failed logins allowed per client IP within {@code failureWindow}
 * @param failureWindow how long failed logins are counted, and how long a lockout lasts
 */
@ConfigurationProperties("salon.security")
public record SecurityProperties(
		@Nullable String rememberMeKey,
		@DefaultValue("30d") Duration rememberMeValidity,
		@DefaultValue("5") int maxFailuresPerPhone,
		@DefaultValue("20") int maxFailuresPerIp,
		@DefaultValue("15m") Duration failureWindow) {
}
