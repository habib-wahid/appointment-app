package com.salon.appointment_api.scheduling;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.salon.appointment_api.salon.SalonSettings;
import com.salon.appointment_api.salon.Salons;
import com.salon.appointment_api.shared.ApiException;
import com.salon.appointment_api.staff.BarberDaySchedule;
import com.salon.appointment_api.staff.BarberSummary;
import com.salon.appointment_api.staff.Barbers;
import org.jspecify.annotations.Nullable;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The slot check wired to real data (C2, C3): builds the {@link SlotEngine}'s inputs from the salon
 * settings ({@code salon}), the barbers' schedules ({@code staff}) and existing appointments (the
 * {@link OccupiedIntervals} port, implemented by {@code booking}), then asks the engine.
 *
 * <p>This is the one slot check (BR2, BR9): the public availability endpoints, online booking,
 * walk-ins and reschedules all go through it. Rule values always come from the salon settings
 * (BR3–BR6); nothing is hard-coded. "Any available" tries the active barbers in
 * {@link Barbers#activeInOrder} order (BR8).
 */
@Service
@Transactional(readOnly = true)
public class Availability {

	/**
	 * Used while no module implements the port: no appointments exist before booking.
	 * TODO(2.6 part B): booking implements the port; inject it directly and delete this fallback, so
	 * a missing adapter fails at startup instead of showing every slot as free.
	 */
	private static final OccupiedIntervals NO_APPOINTMENTS = (salonId, barberId, from, to) -> List.of();

	private final Salons salons;

	private final Barbers barbers;

	private final ObjectProvider<OccupiedIntervals> occupiedIntervals;

	private final SlotEngine slotEngine;

	private final AnyAvailableBarber anyAvailable;

	private final Clock clock;

	Availability(Salons salons, Barbers barbers, ObjectProvider<OccupiedIntervals> occupiedIntervals, Clock clock) {
		this.salons = salons;
		this.barbers = barbers;
		this.occupiedIntervals = occupiedIntervals;
		this.clock = clock;
		this.slotEngine = new SlotEngine(clock);
		this.anyAvailable = new AnyAvailableBarber(slotEngine);
	}

	/**
	 * Free start times on {@code date} (salon zone), ascending, each with the barber it belongs to.
	 * With a {@code barberId}, only that barber's starts; without one ("any available", BR8), every
	 * start free for at least one active barber, with the first free barber in list order. A date
	 * outside the booking window (BR5) or in the past gives an empty list.
	 *
	 * @throws ApiException 404 when {@code barberId} is not an active barber of the salon
	 */
	public List<AssignedSlot> freeSlots(@Nullable UUID barberId, Duration serviceDuration, LocalDate date,
			BookingActor bookedBy) {
		SalonSettings salon = salons.current();
		if (barberId == null) {
			return anyAvailable.freeStartTimes(anyQuery(salon, date, serviceDuration, bookedBy));
		}
		requireActive(salon, barberId);
		return query(salon, barberId, date, serviceDuration, bookedBy)
			.map(q -> slotEngine.freeStartTimes(q).stream().map(start -> new AssignedSlot(start, barberId)).toList())
			.orElse(List.of());
	}

	/**
	 * Whether {@code start} is a free start time for the barber (BR2–BR6). False for an unknown or
	 * inactive barber. Booking calls this again inside its transaction, right before the insert.
	 */
	public boolean isFree(UUID barberId, Duration serviceDuration, Instant start, BookingActor bookedBy) {
		SalonSettings salon = salons.current();
		LocalDate date = LocalDate.ofInstant(start, salon.zone());
		return query(salon, barberId, date, serviceDuration, bookedBy)
			.map(q -> slotEngine.isFree(q, start))
			.orElse(false);
	}

	/**
	 * "Any available" (BR8): the first active barber, in list order, for whom {@code start} is free;
	 * empty if it is free for nobody.
	 */
	public Optional<UUID> assign(Duration serviceDuration, Instant start, BookingActor bookedBy) {
		SalonSettings salon = salons.current();
		LocalDate date = LocalDate.ofInstant(start, salon.zone());
		return anyAvailable.assign(anyQuery(salon, date, serviceDuration, bookedBy), start);
	}

	/**
	 * Every date of the booking window, from the salon's today to today + booking window days
	 * (BR5, the same range the slot engine accepts), with whether it can have free starts. An
	 * {@link DayState#OPEN} day may still have no free start left (fully booked, or today after
	 * the last start that respects minimum notice).
	 *
	 * @throws ApiException 404 when {@code barberId} is not an active barber of the salon
	 */
	public List<DayAvailability> days(@Nullable UUID barberId) {
		SalonSettings salon = salons.current();
		List<UUID> candidates = barberId == null
				? barbers.activeInOrder(salon.salonId()).stream().map(BarberSummary::id).toList()
				: List.of(requireActive(salon, barberId));
		LocalDate today = LocalDate.ofInstant(clock.instant(), salon.zone());
		List<DayAvailability> days = new ArrayList<>();
		for (int i = 0; i <= salon.rules().bookingWindowDays(); i++) {
			LocalDate date = today.plusDays(i);
			days.add(new DayAvailability(date, stateOf(salon, candidates, date)));
		}
		return days;
	}

	private DayState stateOf(SalonSettings salon, List<UUID> candidates, LocalDate date) {
		if (!salonDay(salon, date).isOpen()) {
			return DayState.CLOSED;
		}
		boolean anyoneWorks = candidates.stream()
			.flatMap(id -> barbers.schedule(salon.salonId(), id, date).stream())
			.anyMatch(BarberDaySchedule::isWorking);
		return anyoneWorks ? DayState.OPEN : DayState.OFF;
	}

	private UUID requireActive(SalonSettings salon, UUID barberId) {
		boolean active = barbers.activeInOrder(salon.salonId()).stream().anyMatch(b -> b.id().equals(barberId));
		if (!active) {
			throw ApiException.notFound("No barber with id " + barberId + ".");
		}
		return barberId;
	}

	private AnyAvailableQuery anyQuery(SalonSettings salon, LocalDate date, Duration serviceDuration,
			BookingActor bookedBy) {
		List<CandidateBarber> candidates = barbers.activeInOrder(salon.salonId()).stream()
			.flatMap(b -> barberDay(salon, b.id(), date).map(day -> new CandidateBarber(b.id(), day)).stream())
			.toList();
		return new AnyAvailableQuery(date, salon.zone(), salonDay(salon, date), candidates, serviceDuration,
				rules(salon), bookedBy);
	}

	private Optional<SlotQuery> query(SalonSettings salon, UUID barberId, LocalDate date, Duration serviceDuration,
			BookingActor bookedBy) {
		return barberDay(salon, barberId, date).map(day -> new SlotQuery(date, salon.zone(), salonDay(salon, date),
				day, serviceDuration, rules(salon), bookedBy));
	}

	/** The barber's day; an inactive barber gets no working hours, so nothing is free (BR2). */
	private Optional<BarberDay> barberDay(SalonSettings salon, UUID barberId, LocalDate date) {
		return barbers.schedule(salon.salonId(), barberId, date).map(schedule -> {
			List<TimeRange> hours = schedule.active()
					? schedule.workingHours().stream().map(w -> new TimeRange(w.start(), w.end())).toList()
					: List.of();
			List<TimeRange> blocks = schedule.timeBlocks().stream().map(b -> new TimeRange(b.start(), b.end()))
				.toList();
			List<OccupiedInterval> occupied = schedule.isWorking()
					? occupiedOn(salon.salonId(), barberId, date, salon.zone())
					: List.of();
			return new BarberDay(hours, schedule.weeklyOffDay(), schedule.onLeave(), blocks, occupied);
		});
	}

	private List<OccupiedInterval> occupiedOn(UUID salonId, UUID barberId, LocalDate date, ZoneId zone) {
		Instant from = date.atStartOfDay(zone).toInstant();
		Instant to = date.plusDays(1).atStartOfDay(zone).toInstant();
		return occupiedIntervals.getIfAvailable(() -> NO_APPOINTMENTS).forBarber(salonId, barberId, from, to);
	}

	private static SalonDay salonDay(SalonSettings salon, LocalDate date) {
		List<TimeRange> hours = salon.hoursOn(date.getDayOfWeek())
			.map(h -> List.of(new TimeRange(h.open(), h.close())))
			.orElse(List.of());
		return new SalonDay(hours, salon.isHoliday(date));
	}

	private static SlotRules rules(SalonSettings salon) {
		var rules = salon.rules();
		return new SlotRules(rules.slotInterval(), rules.buffer(), rules.bookingWindowDays(), rules.minimumNotice());
	}

}
