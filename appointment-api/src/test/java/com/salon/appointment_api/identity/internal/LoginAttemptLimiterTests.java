package com.salon.appointment_api.identity.internal;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginAttemptLimiterTests {

	MutableClock clock = new MutableClock(Instant.parse("2026-12-17T04:00:00Z"));

	LoginAttemptLimiter limiter = new LoginAttemptLimiter(
			new SecurityProperties(null, Duration.ofDays(30), 3, 5, Duration.ofMinutes(15)), clock);

	@Test
	void blocksPhoneAfterMaxFailuresUntilWindowEnds_A8() {
		failTimes("01711111111", "10.0.0.1", 3);

		assertThat(limiter.retryAfter("01711111111", "10.0.0.2")).contains(Duration.ofMinutes(15));

		clock.advance(Duration.ofMinutes(10));
		assertThat(limiter.retryAfter("01711111111", "10.0.0.2")).contains(Duration.ofMinutes(5));

		clock.advance(Duration.ofMinutes(5));
		assertThat(limiter.retryAfter("01711111111", "10.0.0.2")).isEmpty();
	}

	@Test
	void countsPhoneFormatsAsTheSameNumber_A8() {
		limiter.recordFailure("+880 1711-111111", "10.0.0.1");
		limiter.recordFailure("8801711111111", "10.0.0.2");
		limiter.recordFailure("01711111111", "10.0.0.3");

		assertThat(limiter.retryAfter("01711111111", "10.0.0.9")).isPresent();
	}

	@Test
	void blocksIpAfterMaxFailuresAcrossPhones_A8() {
		for (int i = 0; i < 5; i++) {
			limiter.recordFailure("0171111111" + i, "10.0.0.1");
		}

		assertThat(limiter.retryAfter("01799999999", "10.0.0.1")).isPresent();
		assertThat(limiter.retryAfter("01799999999", "10.0.0.2")).isEmpty();
	}

	@Test
	void allowsAttemptsBelowTheLimit_A8() {
		failTimes("01711111111", "10.0.0.1", 2);

		assertThat(limiter.retryAfter("01711111111", "10.0.0.1")).isEmpty();
	}

	@Test
	void successClearsPhoneFailures_A8() {
		failTimes("01711111111", "10.0.0.1", 2);
		limiter.recordSuccess("01711111111");
		failTimes("01711111111", "10.0.0.1", 2);

		assertThat(limiter.retryAfter("01711111111", "10.0.0.2")).isEmpty();
	}

	private void failTimes(String phone, String ip, int times) {
		for (int i = 0; i < times; i++) {
			limiter.recordFailure(phone, ip);
		}
	}

	static final class MutableClock extends Clock {

		private Instant now;

		MutableClock(Instant now) {
			this.now = now;
		}

		void advance(Duration duration) {
			now = now.plus(duration);
		}

		@Override
		public ZoneId getZone() {
			return ZoneId.of("UTC");
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}

	}

}
