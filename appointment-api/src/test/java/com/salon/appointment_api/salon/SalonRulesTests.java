package com.salon.appointment_api.salon;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Domain invariants of the salon's public records, without Spring. */
class SalonRulesTests {

	static final Duration MIN_15 = Duration.ofMinutes(15);

	@Test
	void slotIntervalMustBe15Or30_BR3() {
		assertThatIllegalArgumentException().isThrownBy(() -> rules(Duration.ofMinutes(20), MIN_15, 7, 2));
		assertThat(rules(Duration.ofMinutes(30), MIN_15, 7, 2).slotInterval()).isEqualTo(Duration.ofMinutes(30));
	}

	@Test
	void bufferMustNotBeNegative_BR4() {
		assertThatIllegalArgumentException().isThrownBy(() -> rules(MIN_15, Duration.ofMinutes(-1), 7, 2));
		assertThat(rules(MIN_15, Duration.ZERO, 7, 2).buffer()).isZero();
	}

	@Test
	void bookingWindowMustBeAtLeastOneDay_BR5() {
		assertThatIllegalArgumentException().isThrownBy(() -> rules(MIN_15, MIN_15, 0, 2));
	}

	@Test
	void phoneLimitMustBeAtLeastOne_BR10() {
		assertThatIllegalArgumentException().isThrownBy(() -> rules(MIN_15, MIN_15, 7, 0));
	}

	@Test
	void closingTimeMustBeAfterOpeningTime_A3() {
		assertThatIllegalArgumentException()
			.isThrownBy(() -> new OpeningHours(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(10, 0)));
	}

	@Test
	void openingHoursAreSortedSaturdayFirst_A3() {
		OpeningHours friday = new OpeningHours(DayOfWeek.FRIDAY, LocalTime.of(15, 0), LocalTime.of(21, 0));
		OpeningHours monday = new OpeningHours(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(21, 0));
		OpeningHours saturday = new OpeningHours(DayOfWeek.SATURDAY, LocalTime.of(10, 0), LocalTime.of(21, 0));

		SalonSettings settings = new SalonSettings(UUID.randomUUID(), "n", "p", ZoneId.of("Asia/Dhaka"),
				List.of(friday, monday, saturday), new TreeSet<>(), rules(MIN_15, MIN_15, 7, 2));

		assertThat(settings.openingHours()).containsExactly(saturday, monday, friday);
		assertThat(settings.hoursOn(DayOfWeek.SUNDAY)).isEmpty();
	}

	private static SalonRules rules(Duration interval, Duration buffer, int windowDays, int phoneLimit) {
		return new SalonRules(interval, buffer, windowDays, Duration.ofMinutes(30), Duration.ofMinutes(60), phoneLimit,
				MIN_15);
	}

}
