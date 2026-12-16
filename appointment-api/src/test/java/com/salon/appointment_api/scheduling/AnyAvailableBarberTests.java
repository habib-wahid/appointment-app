package com.salon.appointment_api.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

/**
 * Pure unit tests for "any available" (C2, BR8): no Spring, fixed {@link Clock}.
 * Fixture: salon in Asia/Dhaka, open 10:00–20:00; 30 min service, 30 min interval, 5 min buffer,
 * 7 day booking window, 30 min minimum notice. "Now" is the day before at 08:00.
 *
 * <p>BR8 says "the first free barber for the slot". "First" is read as the first barber, in the
 * order the caller lists the candidates, for whom the slot is free.
 */
class AnyAvailableBarberTests {

	static final ZoneId DHAKA = ZoneId.of("Asia/Dhaka");
	static final LocalDate DAY = LocalDate.of(2026, 12, 20);
	static final Instant DAY_BEFORE_8AM = at(DAY.minusDays(1), "08:00");
	static final SalonDay OPEN = new SalonDay(List.of(range("10:00", "20:00")), false);
	static final SlotRules RULES = new SlotRules(
			Duration.ofMinutes(30), Duration.ofMinutes(5), 7, Duration.ofMinutes(30));

	static final UUID ALI = UUID.fromString("00000000-0000-0000-0000-00000000000a");
	static final UUID BABU = UUID.fromString("00000000-0000-0000-0000-00000000000b");
	static final UUID KARIM = UUID.fromString("00000000-0000-0000-0000-00000000000c");

	// ---- C2: union of free start times across barbers ----

	@Test
	void freeStartTimesAreTheUnionAcrossBarbers_C2() {
		var ali = candidate(ALI, works("10:00", "14:00"));
		var babu = candidate(BABU, works("14:00", "20:00"));

		var slots = anyAvailable(DAY_BEFORE_8AM).freeStartTimes(query(ali, babu));

		// 13:30 + 35 min runs past Ali's 14:00 and starts before Babu's 14:00: free for no one.
		var expected = new ArrayList<LocalTime>();
		expected.addAll(grid("10:00", "13:00"));
		expected.addAll(grid("14:00", "19:00"));
		assertThat(times(slots)).containsExactlyElementsOf(expected);
	}

	@Test
	void startTimeFreeForNoBarberIsNotOffered_C2_BR8() {
		var ali = candidate(ALI, works("10:00", "20:00", occupied("12:00")));
		var babu = candidate(BABU, works("10:00", "20:00", occupied("12:00")));

		var slots = anyAvailable(DAY_BEFORE_8AM).freeStartTimes(query(ali, babu));

		// 11:30 + 35 min overlaps 12:00; 12:00 overlaps; 12:30 starts before 12:35.
		assertThat(times(slots)).doesNotContain(LocalTime.of(11, 30), LocalTime.of(12, 0), LocalTime.of(12, 30))
				.contains(LocalTime.of(11, 0), LocalTime.of(13, 0));
	}

	@Test
	void freeStartTimesAreAscendingWithEachStartOnce_C2() {
		var ali = candidate(ALI, works("10:00", "20:00"));
		var babu = candidate(BABU, works("10:00", "20:00"));

		var slots = anyAvailable(DAY_BEFORE_8AM).freeStartTimes(query(ali, babu));

		assertThat(times(slots)).containsExactlyElementsOf(grid("10:00", "19:00"));
		assertThat(slots).allSatisfy(slot -> assertThat(slot.start().getZone()).isEqualTo(DHAKA));
	}

	@Test
	void noStartTimesWhenThereAreNoCandidateBarbers_C2() {
		assertThat(anyAvailable(DAY_BEFORE_8AM).freeStartTimes(query())).isEmpty();
	}

	@Test
	void noStartTimesOnSalonHoliday_C2_BR2() {
		var holiday = new SalonDay(List.of(range("10:00", "20:00")), true);
		var q = query(holiday, candidate(ALI, works("10:00", "20:00")), candidate(BABU, works("10:00", "20:00")));

		assertThat(anyAvailable(DAY_BEFORE_8AM).freeStartTimes(q)).isEmpty();
	}

	// ---- BR8: the first free barber for the slot is assigned ----

	@Test
	void firstListedBarberIsAssignedWhenSeveralAreFree_BR8() {
		var ali = candidate(ALI, works("10:00", "20:00"));
		var babu = candidate(BABU, works("10:00", "20:00"));

		var aliFirst = anyAvailable(DAY_BEFORE_8AM).freeStartTimes(query(ali, babu));
		var babuFirst = anyAvailable(DAY_BEFORE_8AM).freeStartTimes(query(babu, ali));

		assertThat(aliFirst).extracting(AssignedSlot::barberId).containsOnly(ALI);
		assertThat(babuFirst).extracting(AssignedSlot::barberId).containsOnly(BABU);
	}

	@Test
	void nextFreeBarberIsAssignedWhenFirstIsBusy_BR8() {
		var ali = candidate(ALI, works("10:00", "20:00", occupied("11:00")));
		var babu = candidate(BABU, works("10:00", "20:00"));

		var byStart = byStart(anyAvailable(DAY_BEFORE_8AM).freeStartTimes(query(ali, babu)));

		assertThat(byStart.get(LocalTime.of(10, 0))).isEqualTo(ALI);
		// 10:30 + 35 min overlaps Ali's 11:00; 11:00 is taken; 11:30 starts before Ali's 11:35.
		assertThat(byStart.get(LocalTime.of(10, 30))).isEqualTo(BABU);
		assertThat(byStart.get(LocalTime.of(11, 0))).isEqualTo(BABU);
		assertThat(byStart.get(LocalTime.of(11, 30))).isEqualTo(BABU);
		assertThat(byStart.get(LocalTime.of(12, 0))).isEqualTo(ALI);
	}

	@Test
	void barberOnLeaveOrOffDayIsNeverAssigned_BR8_BR2() {
		var onLeave = candidate(ALI, new BarberDay(List.of(range("10:00", "20:00")), false, true, List.of(), List.of()));
		var offDay = candidate(BABU, new BarberDay(List.of(range("10:00", "20:00")), true, false, List.of(), List.of()));
		var karim = candidate(KARIM, works("10:00", "20:00"));

		var slots = anyAvailable(DAY_BEFORE_8AM).freeStartTimes(query(onLeave, offDay, karim));

		assertThat(slots).isNotEmpty().extracting(AssignedSlot::barberId).containsOnly(KARIM);
	}

	@Test
	void barberWithTimeBlockIsSkippedDuringTheBlock_BR8_BR2() {
		var ali = candidate(ALI, new BarberDay(
				List.of(range("10:00", "20:00")), false, false, List.of(range("13:00", "14:00")), List.of()));
		var babu = candidate(BABU, works("10:00", "20:00"));

		var byStart = byStart(anyAvailable(DAY_BEFORE_8AM).freeStartTimes(query(ali, babu)));

		assertThat(byStart.get(LocalTime.of(12, 0))).isEqualTo(ALI);
		assertThat(byStart.get(LocalTime.of(13, 0))).isEqualTo(BABU);
		assertThat(byStart.get(LocalTime.of(14, 0))).isEqualTo(ALI);
	}

	@Test
	void minimumNoticeAppliesToEveryBarberForCustomer_BR8_BR6() {
		var ali = candidate(ALI, works("10:00", "20:00"));
		var babu = candidate(BABU, works("10:00", "20:00"));

		var slots = anyAvailable(at(DAY, "10:31")).freeStartTimes(query(ali, babu));

		assertThat(times(slots)).first().isEqualTo(LocalTime.of(11, 30));
	}

	@Test
	void ownerIsExemptFromMinimumNoticeButNotFromPassedStarts_BR8_BR9() {
		var ali = candidate(ALI, works("10:00", "20:00", occupied("11:00")));
		var babu = candidate(BABU, works("10:00", "20:00"));
		var q = query(OPEN, BookingActor.OWNER, ali, babu);

		var slots = anyAvailable(at(DAY, "10:31")).freeStartTimes(q);

		// 10:30 has passed; 11:00 is inside minimum notice but the owner is exempt; Ali is busy then.
		assertThat(slots).first().satisfies(slot -> {
			assertThat(slot.start().toLocalTime()).isEqualTo(LocalTime.of(11, 0));
			assertThat(slot.barberId()).isEqualTo(BABU);
		});
		assertThat(anyAvailable(at(DAY, "10:31")).assign(q, at(DAY, "10:30"))).isEmpty();
	}

	@Test
	void salonOpeningHoursLimitEveryBarber_BR8_BR2() {
		var shortDay = new SalonDay(List.of(range("12:00", "16:00")), false);
		var q = query(shortDay, candidate(ALI, works("10:00", "20:00")), candidate(BABU, works("10:00", "20:00")));

		var slots = anyAvailable(DAY_BEFORE_8AM).freeStartTimes(q);

		assertThat(times(slots)).containsExactlyElementsOf(grid("12:00", "15:00"));
	}

	@Test
	void noStartTimesBeyondTheBookingWindow_BR8_BR5() {
		var ali = candidate(ALI, works("10:00", "20:00"));
		// "Now" is DAY-1, so DAY+7 is today + 8 days: one past the 7 day window.
		var q = new AnyAvailableQuery(DAY.plusDays(7), DHAKA, OPEN, List.of(ali), Duration.ofMinutes(30), RULES,
				BookingActor.CUSTOMER);

		assertThat(anyAvailable(DAY_BEFORE_8AM).freeStartTimes(q)).isEmpty();
	}

	@Test
	void everyBarberIsCheckedAgainstTheSameNow_BR8() {
		// The clock moves 1 ms per read, from 1 ms before the midnight that makes DAY+7 bookable.
		// If each barber saw a different "now", Ali (first, free) would get nothing and Babu all.
		var ali = candidate(ALI, works("10:00", "20:00"));
		var babu = candidate(BABU, works("10:00", "20:00"));
		var q = new AnyAvailableQuery(DAY.plusDays(7), DHAKA, OPEN, List.of(ali, babu), Duration.ofMinutes(30),
				RULES, BookingActor.CUSTOMER);
		var justBeforeMidnight = at(DAY, "00:00").minusMillis(1);

		var slots = new AnyAvailableBarber(new SlotEngine(new TickingClock(justBeforeMidnight))).freeStartTimes(q);
		var assigned = new AnyAvailableBarber(new SlotEngine(new TickingClock(justBeforeMidnight)))
				.assign(q, at(DAY.plusDays(7), "10:00"));

		assertThat(slots).extracting(AssignedSlot::barberId).doesNotContain(BABU);
		assertThat(assigned).isNotEqualTo(java.util.Optional.of(BABU));
	}

	// ---- assign: re-check one chosen start before insert ----

	@Test
	void assignReturnsFirstFreeBarberForStart_BR8() {
		var ali = candidate(ALI, works("10:00", "20:00", occupied("11:00")));
		var babu = candidate(BABU, works("10:00", "20:00"));

		var engine = anyAvailable(DAY_BEFORE_8AM);

		assertThat(engine.assign(query(ali, babu), at(DAY, "10:00"))).contains(ALI);
		assertThat(engine.assign(query(ali, babu), at(DAY, "11:00"))).contains(BABU);
		assertThat(engine.assign(query(babu, ali), at(DAY, "10:00"))).contains(BABU);
	}

	@Test
	void assignReturnsEmptyWhenNoBarberIsFree_BR8() {
		var ali = candidate(ALI, works("10:00", "20:00", occupied("12:00")));
		var babu = candidate(BABU, works("10:00", "20:00", occupied("12:00")));

		assertThat(anyAvailable(DAY_BEFORE_8AM).assign(query(ali, babu), at(DAY, "12:00"))).isEmpty();
	}

	@Test
	void assignReturnsEmptyForStartOffTheGrid_BR8_BR3() {
		var ali = candidate(ALI, works("10:00", "20:00"));

		assertThat(anyAvailable(DAY_BEFORE_8AM).assign(query(ali), at(DAY, "10:10"))).isEmpty();
	}

	@Test
	void assignAgreesWithFreeStartTimesForEveryStart_BR8() {
		var ali = candidate(ALI, works("10:00", "14:00", occupied("11:00")));
		var babu = candidate(BABU, works("12:00", "20:00", occupied("15:00")));
		var karim = candidate(KARIM, works("10:00", "20:00", occupied("11:00"), occupied("16:00")));
		var engine = anyAvailable(DAY_BEFORE_8AM);
		var q = query(ali, babu, karim);

		var listed = byStart(engine.freeStartTimes(q));

		for (int minute = 9 * 60; minute <= 20 * 60; minute += 15) {
			var t = LocalTime.of(minute / 60, minute % 60);
			assertThat(engine.assign(q, at(DAY, t.toString())))
					.as("assign(%s)", t)
					.isEqualTo(java.util.Optional.ofNullable(listed.get(t)));
		}
	}

	@Test
	void assignReturnsEmptyWhenThereAreNoCandidateBarbers_BR8() {
		assertThat(anyAvailable(DAY_BEFORE_8AM).assign(query(), at(DAY, "10:00"))).isEmpty();
	}

	@Test
	void assignReturnsEmptyForStartOnAnotherDate_BR8() {
		var ali = candidate(ALI, works("10:00", "20:00"));

		assertThat(anyAvailable(DAY_BEFORE_8AM).assign(query(ali), at(DAY.plusDays(1), "10:00"))).isEmpty();
	}

	// ---- input validation ----

	@Test
	void rejectsNonPositiveServiceDurationEvenWithNoCandidates() {
		assertThatIllegalArgumentException().isThrownBy(() -> new AnyAvailableQuery(
				DAY, DHAKA, OPEN, List.of(), Duration.ZERO, RULES, BookingActor.CUSTOMER));
	}

	@Test
	void rejectsTheSameBarberListedTwice() {
		var ali = candidate(ALI, works("10:00", "20:00"));

		assertThatIllegalArgumentException().isThrownBy(() -> query(ali, ali));
	}

	// ---- helpers ----

	static AnyAvailableBarber anyAvailable(Instant now) {
		return new AnyAvailableBarber(new SlotEngine(Clock.fixed(now, ZoneId.of("UTC"))));
	}

	static AnyAvailableQuery query(CandidateBarber... barbers) {
		return query(OPEN, barbers);
	}

	static AnyAvailableQuery query(SalonDay salon, CandidateBarber... barbers) {
		return query(salon, BookingActor.CUSTOMER, barbers);
	}

	static AnyAvailableQuery query(SalonDay salon, BookingActor bookedBy, CandidateBarber... barbers) {
		return new AnyAvailableQuery(DAY, DHAKA, salon, List.of(barbers), Duration.ofMinutes(30), RULES, bookedBy);
	}

	/** A clock that moves forward 1 ms every time it is read. */
	static final class TickingClock extends Clock {

		private Instant next;

		TickingClock(Instant first) {
			this.next = first;
		}

		@Override
		public Instant instant() {
			Instant now = next;
			next = next.plusMillis(1);
			return now;
		}

		@Override
		public ZoneId getZone() {
			return ZoneId.of("UTC");
		}

		@Override
		public Clock withZone(ZoneId zone) {
			throw new UnsupportedOperationException();
		}

	}

	static CandidateBarber candidate(UUID id, BarberDay day) {
		return new CandidateBarber(id, day);
	}

	static BarberDay works(String from, String to, OccupiedInterval... occupied) {
		return new BarberDay(List.of(range(from, to)), false, false, List.of(), List.of(occupied));
	}

	/** An existing 30 min appointment plus 5 min buffer starting at {@code time} on DAY. */
	static OccupiedInterval occupied(String time) {
		return OccupiedInterval.of(at(DAY, time), Duration.ofMinutes(30), Duration.ofMinutes(5));
	}

	static Instant at(LocalDate date, String time) {
		return ZonedDateTime.of(date, LocalTime.parse(time), DHAKA).toInstant();
	}

	static TimeRange range(String start, String end) {
		return new TimeRange(LocalTime.parse(start), LocalTime.parse(end));
	}

	static List<LocalTime> times(List<AssignedSlot> slots) {
		return slots.stream().map(slot -> slot.start().toLocalTime()).toList();
	}

	static Map<LocalTime, UUID> byStart(List<AssignedSlot> slots) {
		var map = new LinkedHashMap<LocalTime, UUID>();
		slots.forEach(slot -> map.put(slot.start().toLocalTime(), slot.barberId()));
		return map;
	}

	/** Every 30 min from {@code first} to {@code last}, inclusive. */
	static List<LocalTime> grid(String first, String last) {
		var out = new ArrayList<LocalTime>();
		for (var t = LocalTime.parse(first); !t.isAfter(LocalTime.parse(last)); t = t.plusMinutes(30)) {
			out.add(t);
		}
		return out;
	}

}
