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
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Pure unit tests for the slot engine: no Spring, fixed {@link Clock}.
 * Fixture: salon in Asia/Dhaka, open 10:00–20:00; barber works 10:00–20:00; 30 min interval,
 * 5 min buffer, 7 day booking window, 30 min minimum notice. "Now" is the day before at 08:00.
 */
class SlotEngineTests {

	static final ZoneId DHAKA = ZoneId.of("Asia/Dhaka");
	static final LocalDate DAY = LocalDate.of(2026, 12, 20);
	static final Instant DAY_BEFORE_8AM = at(DAY.minusDays(1), "08:00");

	static final TimeRange OPEN_ALL_DAY = range("10:00", "20:00");
	static final SlotRules DEFAULT_RULES = new SlotRules(
			Duration.ofMinutes(30), Duration.ofMinutes(5), 7, Duration.ofMinutes(30));

	// ---- BR2: barber working, salon open, full duration + buffer fits ----

	@Test
	void everyGridStartIsFreeOnAnOpenDayWithNoAppointments_BR2_BR3() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().build());

		assertThat(times(slots)).containsExactlyElementsOf(grid("10:00", "19:00", 30));
	}

	@Test
	void slotIsFreeWhenDurationPlusBufferEndsExactlyAtClosing_BR2() {
		// 25 min service + 5 min buffer from 19:30 ends at 20:00 = closing.
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().serviceMinutes(25).build());

		assertThat(times(slots)).last().isEqualTo(LocalTime.of(19, 30));
	}

	@Test
	void slotIsNotFreeWhenBufferWouldRunPastClosing_BR2_BR4() {
		// 30 min service + 5 min buffer from 19:30 would end at 20:05.
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().serviceMinutes(30).build());

		assertThat(times(slots)).doesNotContain(LocalTime.of(19, 30)).last().isEqualTo(LocalTime.of(19, 0));
	}

	@Test
	void noSlotIsFreeOnBarbersWeeklyOffDay_BR2() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().weeklyOffDay().build());

		assertThat(slots).isEmpty();
	}

	@Test
	void noSlotIsFreeWhenBarberIsOnLeave_BR2() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().onLeave().build());

		assertThat(slots).isEmpty();
	}

	@Test
	void noSlotIsFreeOnSalonHoliday_BR2() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().holiday().build());

		assertThat(slots).isEmpty();
	}

	@Test
	void noSlotIsFreeWhenSalonHasNoOpeningHoursThatDay_BR2() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().openingHours().build());

		assertThat(slots).isEmpty();
	}

	@Test
	void noSlotIsFreeWhenBarberHasNoWorkingHoursThatDay_BR2() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().workingHours().build());

		assertThat(slots).isEmpty();
	}

	@Test
	void slotIsNotFreeOutsideBarbersWorkingHours_BR2() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().workingHours(range("12:00", "16:00")).build());

		// 15:00 + 35 min = 15:35 fits; 15:30 + 35 min = 16:05 does not.
		assertThat(times(slots)).containsExactlyElementsOf(grid("12:00", "15:00", 30));
	}

	@Test
	void slotIsNotFreeWhenSalonClosesBeforeBarberStopsWorking_BR2() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query()
				.openingHours(range("10:00", "14:00"))
				.workingHours(range("12:00", "20:00"))
				.build());

		assertThat(times(slots)).containsExactly(LocalTime.of(12, 0), LocalTime.of(12, 30), LocalTime.of(13, 0));
	}

	@Test
	void slotMustFitInsideOneWorkingWindowWhenHoursAreSplit_BR2() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query()
				.workingHours(range("10:00", "12:00"), range("13:00", "15:00"))
				.build());

		assertThat(times(slots)).containsExactly(
				LocalTime.of(10, 0), LocalTime.of(10, 30), LocalTime.of(11, 0),
				LocalTime.of(13, 0), LocalTime.of(13, 30), LocalTime.of(14, 0));
	}

	@Test
	void slotIsNotFreeDuringTimeBlock_BR2() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().timeBlocks(range("13:00", "14:00")).build());

		assertThat(times(slots))
				.contains(LocalTime.of(12, 0), LocalTime.of(14, 0))
				// 12:30 + 35 min runs into the block.
				.doesNotContain(LocalTime.of(12, 30), LocalTime.of(13, 0), LocalTime.of(13, 30));
	}

	@Test
	void serviceLongerThanTheGapBetweenAppointmentsIsNotOffered_BR2() {
		var occupied = List.of(
				OccupiedInterval.of(at(DAY, "10:00"), Duration.ofMinutes(30), Duration.ofMinutes(5)),
				OccupiedInterval.of(at(DAY, "12:00"), Duration.ofMinutes(30), Duration.ofMinutes(5)));

		var sixtyMinutes = engine(DAY_BEFORE_8AM).freeStartTimes(query().serviceMinutes(60).occupied(occupied).build());
		var thirtyMinutes = engine(DAY_BEFORE_8AM).freeStartTimes(query().serviceMinutes(30).occupied(occupied).build());

		// The 10:35–12:00 gap is 85 min; on the grid only 11:00 starts in it, and 11:00 + 65 min = 12:05.
		assertThat(times(sixtyMinutes)).first().isEqualTo(LocalTime.of(13, 0));
		assertThat(times(thirtyMinutes)).startsWith(LocalTime.of(11, 0), LocalTime.of(13, 0));
	}

	// ---- BR4: buffer and occupied interval ----

	@Test
	void occupiedIntervalCoversServiceDurationPlusBuffer_BR4() {
		var interval = OccupiedInterval.of(at(DAY, "10:00"), Duration.ofMinutes(30), Duration.ofMinutes(5));

		assertThat(interval.start()).isEqualTo(at(DAY, "10:00"));
		assertThat(interval.end()).isEqualTo(at(DAY, "10:35"));
	}

	@Test
	void slotIsFreeWhenItsBufferEndsExactlyWhenTheNextAppointmentStarts_BR4() {
		var next = OccupiedInterval.of(at(DAY, "11:00"), Duration.ofMinutes(30), Duration.ofMinutes(5));

		// 10:30 + 25 min + 5 min buffer = 11:00, touching but not overlapping.
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().serviceMinutes(25).occupied(next).build());

		assertThat(times(slots)).contains(LocalTime.of(10, 30));
	}

	@Test
	void slotIsNotFreeWhenItsBufferOverlapsTheNextAppointment_BR4() {
		var next = OccupiedInterval.of(at(DAY, "11:00"), Duration.ofMinutes(30), Duration.ofMinutes(5));

		// 10:30 + 30 min + 5 min buffer = 11:05, overlapping the 11:00 appointment.
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().serviceMinutes(30).occupied(next).build());

		assertThat(times(slots)).contains(LocalTime.of(10, 0)).doesNotContain(LocalTime.of(10, 30), LocalTime.of(11, 0));
	}

	@Test
	void slotIsNotFreeUntilThePreviousAppointmentsBufferHasEnded_BR4() {
		var previous = OccupiedInterval.of(at(DAY, "10:00"), Duration.ofMinutes(30), Duration.ofMinutes(5));

		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().occupied(previous).build());

		// Occupied until 10:35, so 10:30 is taken and 11:00 is the first free start.
		assertThat(times(slots)).first().isEqualTo(LocalTime.of(11, 0));
	}

	@Test
	void largerBufferSettingRemovesSlotsThatTheDefaultWouldAllow_BR4() {
		var next = OccupiedInterval.of(at(DAY, "11:00"), Duration.ofMinutes(30), Duration.ofMinutes(10));
		var tenMinuteBuffer = new SlotRules(Duration.ofMinutes(30), Duration.ofMinutes(10), 7, Duration.ofMinutes(30));

		// 10:30 + 25 min + 10 min buffer = 11:05.
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(
				query().serviceMinutes(25).rules(tenMinuteBuffer).occupied(next).build());

		assertThat(times(slots)).doesNotContain(LocalTime.of(10, 30));
	}

	// ---- BR3: slot interval grid ----

	@Test
	void fifteenMinuteIntervalOffersMoreStartTimesThanThirty_BR3() {
		var fifteen = new SlotRules(Duration.ofMinutes(15), Duration.ofMinutes(5), 7, Duration.ofMinutes(30));
		var builder = query().workingHours(range("10:00", "11:00")).serviceMinutes(30);

		var withFifteen = engine(DAY_BEFORE_8AM).freeStartTimes(builder.rules(fifteen).build());
		var withThirty = engine(DAY_BEFORE_8AM).freeStartTimes(builder.rules(DEFAULT_RULES).build());

		assertThat(times(withFifteen)).containsExactly(LocalTime.of(10, 0), LocalTime.of(10, 15));
		assertThat(times(withThirty)).containsExactly(LocalTime.of(10, 0));
	}

	@Test
	void startTimesStayOnTheGridWhenOpeningTimeIsOffGrid_BR3() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query()
				.openingHours(range("10:15", "12:00"))
				.build());

		assertThat(times(slots)).containsExactly(LocalTime.of(10, 30), LocalTime.of(11, 0));
	}

	@Test
	void startTimesStayOnTheGridAfterAnAppointmentEndsOffGrid_BR3() {
		var previous = OccupiedInterval.of(at(DAY, "10:00"), Duration.ofMinutes(40), Duration.ofMinutes(5));

		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().occupied(previous).build());

		// Occupied until 10:45; the next start is 11:00, not 10:45.
		assertThat(times(slots)).first().isEqualTo(LocalTime.of(11, 0));
	}

	// ---- BR5: booking window ----

	@Test
	void lastDayOfBookingWindowStillHasSlots_BR5() {
		var today = DAY.minusDays(1);

		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().date(today.plusDays(7)).build());

		assertThat(slots).isNotEmpty();
	}

	@Test
	void noSlotIsFreeBeyondTheBookingWindow_BR5() {
		var today = DAY.minusDays(1);

		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().date(today.plusDays(8)).build());

		assertThat(slots).isEmpty();
	}

	@Test
	void bookingWindowComesFromTheSettings_BR5() {
		var today = DAY.minusDays(1);
		var fourteenDays = new SlotRules(Duration.ofMinutes(30), Duration.ofMinutes(5), 14, Duration.ofMinutes(30));

		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().date(today.plusDays(8)).rules(fourteenDays).build());

		assertThat(slots).isNotEmpty();
	}

	@Test
	void bookingWindowAlsoAppliesToTheOwner_BR5_BR9() {
		var today = DAY.minusDays(1);

		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(
				query().date(today.plusDays(8)).bookedBy(BookingActor.OWNER).build());

		assertThat(slots).isEmpty();
	}

	@Test
	void noSlotIsFreeOnAPastDate_BR5() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().date(DAY.minusDays(2)).build());

		assertThat(slots).isEmpty();
	}

	@Test
	void bookingWindowUsesTheSalonsLocalDateNotUtc_BR5() {
		// 2026-12-19T20:00Z is already 2026-12-20 02:00 in Dhaka, so "today" is the 20th and
		// the 27th is the last day of the window.
		var now = Instant.parse("2026-12-19T20:00:00Z");

		assertThat(engine(now).freeStartTimes(query().date(DAY.plusDays(7)).build())).isNotEmpty();
		assertThat(engine(now).freeStartTimes(query().date(DAY.plusDays(8)).build())).isEmpty();
	}

	// ---- BR6: minimum notice for online bookings ----

	@Test
	void slotExactlyAtMinimumNoticeIsFreeForOnlineBooking_BR6() {
		var slots = engine(at(DAY, "10:30")).freeStartTimes(query().build());

		assertThat(times(slots)).first().isEqualTo(LocalTime.of(11, 0));
	}

	@Test
	void slotOneMinuteInsideMinimumNoticeIsNotFreeForOnlineBooking_BR6() {
		var slots = engine(at(DAY, "10:31")).freeStartTimes(query().build());

		assertThat(times(slots)).first().isEqualTo(LocalTime.of(11, 30));
	}

	@Test
	void minimumNoticeComesFromTheSettings_BR6() {
		var oneHour = new SlotRules(Duration.ofMinutes(30), Duration.ofMinutes(5), 7, Duration.ofHours(1));

		var slots = engine(at(DAY, "10:30")).freeStartTimes(query().rules(oneHour).build());

		assertThat(times(slots)).first().isEqualTo(LocalTime.of(11, 30));
	}

	@Test
	void ownerIsExemptFromMinimumNotice_BR6_BR9() {
		var slots = engine(at(DAY, "10:30")).freeStartTimes(query().bookedBy(BookingActor.OWNER).build());

		assertThat(times(slots)).first().isEqualTo(LocalTime.of(10, 30));
	}

	@Test
	void ownerCannotBookAStartTimeThatHasAlreadyPassed_BR9() {
		var slots = engine(at(DAY, "10:31")).freeStartTimes(query().bookedBy(BookingActor.OWNER).build());

		assertThat(times(slots)).first().isEqualTo(LocalTime.of(11, 0));
	}

	@Test
	void ownerBookingStillFollowsTheOtherSlotRules_BR9() {
		var occupied = OccupiedInterval.of(at(DAY, "11:00"), Duration.ofMinutes(30), Duration.ofMinutes(5));

		var slots = engine(at(DAY, "10:30")).freeStartTimes(query()
				.bookedBy(BookingActor.OWNER)
				.timeBlocks(range("12:00", "13:00"))
				.occupied(occupied)
				.build());

		assertThat(times(slots))
				.doesNotContain(LocalTime.of(10, 30), LocalTime.of(11, 0), LocalTime.of(11, 30),
						LocalTime.of(12, 0), LocalTime.of(12, 30))
				.startsWith(LocalTime.of(13, 0));
	}

	// ---- time zone ----

	@Test
	void startTimesAreReturnedInTheSalonZone() {
		var slots = engine(DAY_BEFORE_8AM).freeStartTimes(query().build());

		assertThat(slots.getFirst().getZone()).isEqualTo(DHAKA);
		assertThat(slots.getFirst().toInstant()).isEqualTo(Instant.parse("2026-12-20T04:00:00Z"));
	}

	// ---- single-start check used by booking (BR2, BR9: one slot check) ----

	@Test
	void isFreeAgreesWithTheListOfFreeStartTimes_BR2() {
		var engine = engine(DAY_BEFORE_8AM);
		var query = query()
				.timeBlocks(range("13:00", "14:00"))
				.occupied(OccupiedInterval.of(at(DAY, "11:00"), Duration.ofMinutes(30), Duration.ofMinutes(5)))
				.build();
		var free = engine.freeStartTimes(query);

		for (LocalTime t : grid("09:00", "20:30", 15)) {
			var start = DAY.atTime(t).atZone(DHAKA).toInstant();
			assertThat(engine.isFree(query, start))
					.as("isFree(%s)", t)
					.isEqualTo(free.stream().anyMatch(s -> s.toInstant().equals(start)));
		}
	}

	@Test
	void startOffTheGridIsNotFree_BR3() {
		assertThat(engine(DAY_BEFORE_8AM).isFree(query().build(), at(DAY, "10:10"))).isFalse();
	}

	@Test
	void startOnAnotherDateIsNotFree() {
		assertThat(engine(DAY_BEFORE_8AM).isFree(query().build(), at(DAY.plusDays(1), "10:00"))).isFalse();
	}

	// ---- input validation ----

	@Test
	void rejectsNonPositiveServiceDuration() {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> query().serviceMinutes(0).build());
	}

	@Test
	void rejectsNonPositiveSlotInterval() {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> new SlotRules(Duration.ZERO, Duration.ofMinutes(5), 7, Duration.ofMinutes(30)));
	}

	@Test
	void rejectsTimeRangeThatDoesNotEndAfterItStarts() {
		assertThatIllegalArgumentException().isThrownBy(() -> range("12:00", "12:00"));
	}

	@Test
	void rejectsOccupiedIntervalThatDoesNotEndAfterItStarts() {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> new OccupiedInterval(at(DAY, "10:00"), at(DAY, "10:00")));
	}

	// ---- helpers ----

	static SlotEngine engine(Instant now) {
		return new SlotEngine(Clock.fixed(now, ZoneId.of("UTC")));
	}

	static Instant at(LocalDate date, String time) {
		return ZonedDateTime.of(date, LocalTime.parse(time), DHAKA).toInstant();
	}

	static TimeRange range(String start, String end) {
		return new TimeRange(LocalTime.parse(start), LocalTime.parse(end));
	}

	static List<LocalTime> times(List<ZonedDateTime> slots) {
		return slots.stream().map(ZonedDateTime::toLocalTime).toList();
	}

	static List<LocalTime> grid(String first, String last, int stepMinutes) {
		var result = new ArrayList<LocalTime>();
		for (var t = LocalTime.parse(first); !t.isAfter(LocalTime.parse(last)); t = t.plusMinutes(stepMinutes)) {
			result.add(t);
		}
		return result;
	}

	static QueryBuilder query() {
		return new QueryBuilder();
	}

	static final class QueryBuilder {

		private LocalDate date = DAY;
		private List<TimeRange> openingHours = List.of(OPEN_ALL_DAY);
		private boolean holiday;
		private List<TimeRange> workingHours = List.of(OPEN_ALL_DAY);
		private boolean weeklyOffDay;
		private boolean onLeave;
		private List<TimeRange> timeBlocks = List.of();
		private List<OccupiedInterval> occupied = List.of();
		private Duration serviceDuration = Duration.ofMinutes(30);
		private SlotRules rules = DEFAULT_RULES;
		private BookingActor actor = BookingActor.CUSTOMER;

		QueryBuilder date(LocalDate date) { this.date = date; return this; }
		QueryBuilder openingHours(TimeRange... ranges) { this.openingHours = List.of(ranges); return this; }
		QueryBuilder holiday() { this.holiday = true; return this; }
		QueryBuilder workingHours(TimeRange... ranges) { this.workingHours = List.of(ranges); return this; }
		QueryBuilder weeklyOffDay() { this.weeklyOffDay = true; return this; }
		QueryBuilder onLeave() { this.onLeave = true; return this; }
		QueryBuilder timeBlocks(TimeRange... ranges) { this.timeBlocks = List.of(ranges); return this; }
		QueryBuilder occupied(OccupiedInterval... intervals) { this.occupied = List.of(intervals); return this; }
		QueryBuilder occupied(List<OccupiedInterval> intervals) { this.occupied = intervals; return this; }
		QueryBuilder serviceMinutes(int minutes) { this.serviceDuration = Duration.ofMinutes(minutes); return this; }
		QueryBuilder rules(SlotRules rules) { this.rules = rules; return this; }
		QueryBuilder bookedBy(BookingActor actor) { this.actor = actor; return this; }

		SlotQuery build() {
			return new SlotQuery(
					date,
					DHAKA,
					new SalonDay(openingHours, holiday),
					new BarberDay(workingHours, weeklyOffDay, onLeave, timeBlocks, occupied),
					serviceDuration,
					rules,
					actor);
		}

	}

}
