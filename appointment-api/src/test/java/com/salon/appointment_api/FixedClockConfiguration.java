package com.salon.appointment_api;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Replaces the application's {@link Clock} with one a test can set, so the time-dependent rules
 * (BR5 booking window, BR6 minimum notice, BR10 "upcoming") are deterministic. Import it next to
 * {@link TestcontainersConfiguration} and call {@link MutableClock#set} in {@code @BeforeEach}.
 */
@TestConfiguration(proxyBeanMethods = false)
public class FixedClockConfiguration {

	/** Saturday 2026-12-19, 09:00 in Asia/Dhaka: one hour before the salon opens. */
	public static final Instant DEFAULT_NOW = Instant.parse("2026-12-19T03:00:00Z");

	@Bean
	@Primary
	MutableClock testClock() {
		return new MutableClock(DEFAULT_NOW);
	}

	/** A clock whose instant the test sets. Not thread-safe beyond a volatile read. */
	public static final class MutableClock extends Clock {

		private volatile Instant now;

		MutableClock(Instant now) {
			this.now = now;
		}

		public void set(Instant instant) {
			this.now = instant;
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return Clock.fixed(now, zone);
		}

		@Override
		public Instant instant() {
			return now;
		}

	}

}
