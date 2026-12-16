package com.salon.appointment_api.identity.internal;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory limit on failed logins, per phone number and per client IP (ADR 0004).
 * Unknown and known phone numbers are counted the same way, so the limit does not
 * reveal whether a number belongs to the owner. One instance only, like the sessions.
 */
public class LoginAttemptLimiter {

	private static final int MAX_TRACKED_KEYS = 10_000;

	private final Map<String, Failures> failures = new ConcurrentHashMap<>();

	private final SecurityProperties properties;

	private final Clock clock;

	public LoginAttemptLimiter(SecurityProperties properties, Clock clock) {
		this.properties = properties;
		this.clock = clock;
	}

	/** How long the caller must wait before trying again, or empty if a login attempt is allowed now. */
	public Optional<Duration> retryAfter(String phone, String ip) {
		Instant now = clock.instant();
		Optional<Duration> byPhone = blockedFor(phoneKey(phone), properties.maxFailuresPerPhone(), now);
		Optional<Duration> byIp = blockedFor(ipKey(ip), properties.maxFailuresPerIp(), now);
		if (byPhone.isPresent() && byIp.isPresent()) {
			return Optional.of(byPhone.get().compareTo(byIp.get()) > 0 ? byPhone.get() : byIp.get());
		}
		return byPhone.or(() -> byIp);
	}

	public void recordFailure(String phone, String ip) {
		Instant now = clock.instant();
		if (failures.size() > MAX_TRACKED_KEYS) {
			failures.values().removeIf(f -> f.expired(now, properties.failureWindow()));
		}
		increment(phoneKey(phone), now);
		increment(ipKey(ip), now);
	}

	public void recordSuccess(String phone) {
		failures.remove(phoneKey(phone));
	}

	/** Forgets all failures. For tests. */
	public void reset() {
		failures.clear();
	}

	private void increment(String key, Instant now) {
		failures.compute(key, (k, f) -> (f == null || f.expired(now, properties.failureWindow()))
				? new Failures(1, now) : new Failures(f.count() + 1, f.windowStart()));
	}

	private Optional<Duration> blockedFor(String key, int max, Instant now) {
		Failures f = failures.get(key);
		if (f == null || f.expired(now, properties.failureWindow()) || f.count() < max) {
			return Optional.empty();
		}
		return Optional.of(Duration.between(now, f.windowStart().plus(properties.failureWindow())));
	}

	private static String phoneKey(String phone) {
		return "phone:" + PhoneNumbers.normalize(phone);
	}

	private static String ipKey(String ip) {
		return "ip:" + ip;
	}

	private record Failures(int count, Instant windowStart) {

		boolean expired(Instant now, Duration window) {
			return !now.isBefore(windowStart.plus(window));
		}

	}

}
