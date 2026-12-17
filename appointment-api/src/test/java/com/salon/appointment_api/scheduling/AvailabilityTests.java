package com.salon.appointment_api.scheduling;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.salon.appointment_api.FixedClockConfiguration;
import com.salon.appointment_api.FixedClockConfiguration.MutableClock;
import com.salon.appointment_api.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link Availability}, the slot check wired to the salon's real data, as booking uses it: the
 * re-check of one start and the BR8 assignment. Existing appointments come from a stub
 * {@link OccupiedIntervals} (booking implements the port in 2.6). "Now" is Saturday 2026-12-19
 * 09:00 Dhaka; 2026-12-23 is a Wednesday (Rahim 10–20, Karim 10–21, Sajib 14–21).
 */
@SpringBootTest
@Import({ TestcontainersConfiguration.class, FixedClockConfiguration.class, AvailabilityTests.StubAppointments.class })
@Transactional
class AvailabilityTests {

	static final UUID RAHIM = UUID.fromString("00000000-0000-0000-0000-0000000000b1");

	static final UUID KARIM = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

	static final Duration HAIRCUT = Duration.ofMinutes(30);

	static final Instant WED_10_00 = Instant.parse("2026-12-23T04:00:00Z");

	static final Instant WED_20_00 = Instant.parse("2026-12-23T14:00:00Z");

	@Autowired
	Availability availability;

	@Autowired
	MutableClock clock;

	@Autowired
	StubAppointments appointments;

	@BeforeEach
	void reset() {
		clock.set(FixedClockConfiguration.DEFAULT_NOW);
		appointments.occupied = List.of();
	}

	@Test
	void assignsTheFirstFreeBarberInListOrder_BR8() {
		assertThat(availability.assign(HAIRCUT, WED_10_00, BookingActor.CUSTOMER)).contains(RAHIM);
		// Rahim stops at 20:00, so 20:00 goes to Karim.
		assertThat(availability.assign(HAIRCUT, WED_20_00, BookingActor.CUSTOMER)).contains(KARIM);
	}

	@Test
	void anExistingAppointmentTakesTheStartAwayFromItsBarber_BR2() {
		appointments.occupied = List.of(new Occupied(RAHIM, OccupiedInterval.of(WED_10_00, HAIRCUT, Duration.ofMinutes(5))));

		assertThat(availability.isFree(RAHIM, HAIRCUT, WED_10_00, BookingActor.CUSTOMER)).isFalse();
		assertThat(availability.isFree(KARIM, HAIRCUT, WED_10_00, BookingActor.CUSTOMER)).isTrue();
		assertThat(availability.assign(HAIRCUT, WED_10_00, BookingActor.CUSTOMER)).contains(KARIM);
	}

	@Test
	void theBufferKeepsTheNextStartFree_BR4() {
		// Rahim's 10:00 haircut occupies 10:00–10:35; 10:30 overlaps it, 11:00 does not.
		appointments.occupied = List.of(new Occupied(RAHIM, OccupiedInterval.of(WED_10_00, HAIRCUT, Duration.ofMinutes(5))));

		assertThat(availability.isFree(RAHIM, HAIRCUT, WED_10_00.plus(Duration.ofMinutes(30)), BookingActor.CUSTOMER))
			.isFalse();
		assertThat(availability.isFree(RAHIM, HAIRCUT, WED_10_00.plus(Duration.ofMinutes(60)), BookingActor.CUSTOMER))
			.isTrue();
	}

	@Test
	void ownerIsExemptFromMinimumNoticeButNotFromThePast_BR6_BR9() {
		clock.set(Instant.parse("2026-12-21T05:50:00Z")); // Monday 11:50 local
		Instant noon = Instant.parse("2026-12-21T06:00:00Z");

		assertThat(availability.isFree(RAHIM, HAIRCUT, noon, BookingActor.CUSTOMER)).isFalse();
		assertThat(availability.isFree(RAHIM, HAIRCUT, noon, BookingActor.OWNER)).isTrue();
		assertThat(availability.isFree(RAHIM, HAIRCUT, noon.minus(Duration.ofMinutes(30)), BookingActor.OWNER)).isFalse();
	}

	@Test
	void unknownBarberIsNeverFree() {
		assertThat(availability.isFree(UUID.randomUUID(), HAIRCUT, WED_10_00, BookingActor.CUSTOMER)).isFalse();
	}

	@Test
	void anyAvailableSlotsCarryTheAssignedBarber_BR8() {
		List<AssignedSlot> slots = availability.freeSlots(null, HAIRCUT, WED_10_00.atZone(java.time.ZoneId.of("Asia/Dhaka"))
			.toLocalDate(), BookingActor.CUSTOMER);

		assertThat(slots.getFirst().barberId()).isEqualTo(RAHIM);
		assertThat(slots.getLast().start().toInstant()).isEqualTo(WED_20_00);
		assertThat(slots.getLast().barberId()).isEqualTo(KARIM);
	}

	record Occupied(UUID barberId, OccupiedInterval interval) {
	}

	/** Stands in for booking's adapter. The configuration class itself is the bean. */
	@TestConfiguration(proxyBeanMethods = false)
	@Primary
	static class StubAppointments implements OccupiedIntervals {

		volatile List<Occupied> occupied = List.of();

		@Override
		public List<OccupiedInterval> forBarber(UUID salonId, UUID barberId, Instant from, Instant to) {
			return occupied.stream()
				.filter(o -> o.barberId().equals(barberId))
				.map(Occupied::interval)
				.filter(i -> i.start().isBefore(to) && from.isBefore(i.end()))
				.toList();
		}

	}

}
