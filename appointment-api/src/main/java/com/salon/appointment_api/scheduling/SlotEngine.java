package com.salon.appointment_api.scheduling;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Computes a barber's free start times on one date (C3). Pure domain logic: no persistence, no
 * Spring; the current time comes from the injected {@link Clock}.
 *
 * <p>A start time {@code s} is free when all of these hold:
 * <ul>
 *   <li>BR3: {@code s} is on the slot interval grid: its local wall-clock time in the salon's zone is a
 *       multiple of the interval after midnight.</li>
 *   <li>BR5: the date is between the salon's local today and today + booking window days.</li>
 *   <li>BR6: for a {@link BookingActor#CUSTOMER customer}, {@code s >= now + minimum notice};
 *       for the {@link BookingActor#OWNER owner}, {@code s >= now} (exempt from BR6, BR9).</li>
 *   <li>BR2/BR4: the whole interval {@code [s, s + service duration + buffer)} lies inside one of the
 *       salon's opening hours and inside one of the barber's working hours, the salon is not on
 *       holiday, the barber is not on their off day or leave, and the interval overlaps no time
 *       block and no existing occupied interval. Touching (end == next start) is not overlap.</li>
 * </ul>
 *
 * <p>Online bookings, walk-ins and reschedules must all use this one check (BR2, BR9):
 * {@link #freeStartTimes} to list slots, {@link #isFree} to re-check a chosen start before insert.
 */
public class SlotEngine {

	private static final long NANOS_PER_DAY = Duration.ofDays(1).toNanos();

	private final Clock clock;

	public SlotEngine(Clock clock) {
		this.clock = Objects.requireNonNull(clock, "clock");
	}

	/** Returns the free start times for the barber on {@code query.date()}, ascending, in the salon's zone. */
	public List<ZonedDateTime> freeStartTimes(SlotQuery query) {
		return freeStartTimes(query, clock.instant());
	}

	/** Returns whether {@code start} is one of the free start times for {@code query} (same rules). */
	public boolean isFree(SlotQuery query, Instant start) {
		return isFree(query, start, clock.instant());
	}

	/**
	 * The current instant. A caller that checks several barbers (see {@link AnyAvailableBarber})
	 * reads it once and passes it to the overloads below, so all barbers see the same "now".
	 */
	Instant now() {
		return clock.instant();
	}

	/** {@link #freeStartTimes(SlotQuery)} against a given {@code now}. */
	List<ZonedDateTime> freeStartTimes(SlotQuery query, Instant now) {
		var free = new ArrayList<ZonedDateTime>();
		if (!dayIsBookable(query, now)) {
			return free;
		}
		long step = query.rules().slotInterval().toNanos();
		for (long nanoOfDay = 0; nanoOfDay < NANOS_PER_DAY; nanoOfDay += step) {
			LocalTime wallClock = LocalTime.ofNanoOfDay(nanoOfDay);
			ZonedDateTime start = query.date().atTime(wallClock).atZone(query.zone());
			// Skip wall-clock times that do not exist in the zone (DST gap); Asia/Dhaka has none.
			if (start.toLocalTime().equals(wallClock) && fits(query, start.toInstant(), now)) {
				free.add(start);
			}
		}
		return free;
	}

	/** {@link #isFree(SlotQuery, Instant)} against a given {@code now}. */
	boolean isFree(SlotQuery query, Instant start, Instant now) {
		ZonedDateTime local = start.atZone(query.zone());
		return local.toLocalDate().equals(query.date())
				&& isOnGrid(local, query.rules().slotInterval())
				&& dayIsBookable(query, now)
				&& fits(query, start, now);
	}

	private static boolean dayIsBookable(SlotQuery query, Instant now) {
		LocalDate today = LocalDate.ofInstant(now, query.zone());
		LocalDate lastBookableDay = today.plusDays(query.rules().bookingWindowDays());
		return !query.date().isBefore(today)
				&& !query.date().isAfter(lastBookableDay)
				&& query.salon().isOpen()
				&& query.barber().isWorking();
	}

	private static boolean isOnGrid(ZonedDateTime local, Duration interval) {
		return local.toLocalTime().toNanoOfDay() % interval.toNanos() == 0;
	}

	private static boolean fits(SlotQuery query, Instant start, Instant now) {
		Instant end = start.plus(query.serviceDuration()).plus(query.rules().buffer());
		return respectsNotice(query, start, now)
				&& insideAny(query.salon().openingHours(), query, start, end)
				&& insideAny(query.barber().workingHours(), query, start, end)
				&& query.barber().timeBlocks().stream().noneMatch(block -> overlaps(block, query, start, end))
				&& query.barber().occupiedIntervals().stream().noneMatch(occupied -> occupied.overlaps(start, end));
	}

	private static boolean respectsNotice(SlotQuery query, Instant start, Instant now) {
		Instant earliest = switch (query.bookedBy()) {
			case CUSTOMER -> now.plus(query.rules().minimumNotice());
			case OWNER -> now;
		};
		return !start.isBefore(earliest);
	}

	private static boolean insideAny(List<TimeRange> ranges, SlotQuery query, Instant start, Instant end) {
		return ranges.stream().anyMatch(range ->
				!start.isBefore(toInstant(query, range.start())) && !end.isAfter(toInstant(query, range.end())));
	}

	private static boolean overlaps(TimeRange range, SlotQuery query, Instant start, Instant end) {
		return toInstant(query, range.start()).isBefore(end) && start.isBefore(toInstant(query, range.end()));
	}

	private static Instant toInstant(SlotQuery query, LocalTime time) {
		return query.date().atTime(time).atZone(query.zone()).toInstant();
	}

}
