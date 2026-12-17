package com.salon.appointment_api.staff.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.salon.appointment_api.salon.Salons;
import com.salon.appointment_api.shared.ApiException;
import com.salon.appointment_api.staff.ConflictingBooking;
import com.salon.appointment_api.staff.UpcomingBookingsCheck;
import org.jspecify.annotations.Nullable;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The owner's time blocks (A7): block a barber's time for lunch, an errand or leaving early,
 * list a day's blocks and remove one. The API speaks instants; a block is stored as a date and
 * wall-clock times in the salon's zone, the shape the slot engine uses (BR2).
 */
@Service
@Transactional
public class TimeBlockManagement {

	/** {@code ProblemDetail.code} of the 409 when a new block falls on existing bookings. */
	public static final String BOOKING_CLASH = "BLOCK_CLASHES_WITH_BOOKINGS";

	/** {@code ProblemDetail.code} of the 409 when a new block overlaps another block of the barber. */
	public static final String BLOCK_OVERLAP = "BLOCK_OVERLAPS_BLOCK";

	private static final String NO_OVERLAP_CONSTRAINT = "barber_time_block_no_overlap";

	private final TimeBlockRepository blocks;

	private final BarberRepository barbers;

	private final Salons salons;

	private final ObjectProvider<UpcomingBookingsCheck> upcomingBookings;

	TimeBlockManagement(TimeBlockRepository blocks, BarberRepository barbers, Salons salons,
			ObjectProvider<UpcomingBookingsCheck> upcomingBookings) {
		this.blocks = blocks;
		this.barbers = barbers;
		this.salons = salons;
		this.upcomingBookings = upcomingBookings;
	}

	/**
	 * Blocks the barber's time. Fails with 400 {@code VALIDATION_FAILED} (end not after start,
	 * not on one date in the salon's zone, not on a whole minute, reason too long), 404 for an
	 * unknown barber, 409 {@value #BLOCK_OVERLAP} when it overlaps one of the barber's blocks and
	 * 409 {@value #BOOKING_CLASH} (listing them) when it falls on bookings. Nothing is saved then.
	 * Blocking outside the working hours or an inactive barber is allowed: it is harmless.
	 */
	public TimeBlockDetails create(UUID salonId, NewTimeBlock request) {
		ZoneId zone = zone();
		String reason = normalized(request.reason());
		validate(request, reason, zone);
		// Write lock on the barber row: serializes with other block saves and, from 2.6, with bookings.
		barbers.lockByIdAndSalonId(request.barberId(), salonId)
			.orElseThrow(() -> ApiException.notFound("No barber with id " + request.barberId() + "."));

		ZonedDateTime start = request.start().atZone(zone);
		ZonedDateTime end = request.end().atZone(zone);
		LocalDate date = start.toLocalDate();
		// Filtered here, not in JPQL: a LocalTime query parameter would be bound with the UTC shift.
		List<TimeBlock> overlapping = blocks.findByBarberIdAndDateOrderByStartAsc(request.barberId(), date).stream()
			.filter(b -> b.overlaps(start.toLocalTime(), end.toLocalTime()))
			.toList();
		if (!overlapping.isEmpty()) {
			throw overlap(overlapping.stream().map(b -> TimeBlockDetails.of(b, zone)).toList());
		}

		List<ConflictingBooking> clashes = upcomingBookings.getIfAvailable(() -> UpcomingBookingsCheck.NONE)
			.bookingsOverlapping(request.barberId(), request.start(), request.end());
		if (!clashes.isEmpty()) {
			throw new ApiException(HttpStatus.CONFLICT, BOOKING_CLASH, clashes.size() == 1
					? "1 booking falls in this time. Move it or cancel it first."
					: clashes.size() + " bookings fall in this time. Move or cancel them first.")
				.with("bookings", clashes);
		}

		TimeBlock block = TimeBlock.create(salonId, request.barberId(), date, start.toLocalTime(), end.toLocalTime(),
				reason);
		try {
			blocks.saveAndFlush(block);
		}
		catch (DataIntegrityViolationException ex) {
			// Another session saved an overlapping block between the check and the insert.
			if (isNoOverlapViolation(ex)) {
				throw overlap(List.of());
			}
			throw ex;
		}
		return TimeBlockDetails.of(block, zone);
	}

	/** The salon's blocks on a date (salon zone), optionally of one barber, sorted by start. */
	@Transactional(readOnly = true)
	public List<TimeBlockDetails> onDate(UUID salonId, LocalDate date, @Nullable UUID barberId) {
		ZoneId zone = zone();
		return blocks.findBySalonIdAndDateOrderByStartAscBarberIdAsc(salonId, date).stream()
			.filter(b -> barberId == null || b.getBarberId().equals(barberId))
			.map(b -> TimeBlockDetails.of(b, zone))
			.toList();
	}

	/** Removes a block; the time is free again. 404 if the salon has no such block. */
	public void delete(UUID salonId, UUID blockId) {
		TimeBlock block = blocks.findByIdAndSalonId(blockId, salonId)
			.orElseThrow(() -> ApiException.notFound("No time block with id " + blockId + "."));
		blocks.delete(block);
	}

	private ZoneId zone() {
		return salons.current().zone();
	}

	private static void validate(NewTimeBlock request, @Nullable String reason, ZoneId zone) {
		List<ScheduleValidator.FieldErrorItem> errors = new ArrayList<>();
		if (!isWholeMinute(request.start())) {
			errors.add(new ScheduleValidator.FieldErrorItem("start", "must be on a whole minute"));
		}
		if (!isWholeMinute(request.end())) {
			errors.add(new ScheduleValidator.FieldErrorItem("end", "must be on a whole minute"));
		}
		if (!request.end().isAfter(request.start())) {
			errors.add(new ScheduleValidator.FieldErrorItem("end", "must be after start"));
		}
		else {
			ZonedDateTime start = request.start().atZone(zone);
			ZonedDateTime end = request.end().atZone(zone);
			if (!end.toLocalDate().equals(start.toLocalDate())) {
				errors.add(new ScheduleValidator.FieldErrorItem("end", "must be on the same day as start"));
			}
			else if (!end.toLocalTime().isAfter(start.toLocalTime())) {
				// Only in a zone with a clock change: later instant, earlier wall-clock time.
				errors.add(new ScheduleValidator.FieldErrorItem("end", "must be after start in the salon's local time"));
			}
		}
		if (reason != null && reason.length() > 100) {
			errors.add(new ScheduleValidator.FieldErrorItem("reason", "must be at most 100 characters"));
		}
		if (!errors.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "The request has invalid fields.")
				.with("errors", errors);
		}
	}

	private static boolean isWholeMinute(Instant instant) {
		return instant.truncatedTo(ChronoUnit.MINUTES).equals(instant);
	}

	private static @Nullable String normalized(@Nullable String reason) {
		if (reason == null || reason.isBlank()) {
			return null;
		}
		return reason.strip();
	}

	private static ApiException overlap(List<TimeBlockDetails> existing) {
		return new ApiException(HttpStatus.CONFLICT, BLOCK_OVERLAP,
				"This barber already has time blocked then. Change the times or remove that block first.")
			.with("blocks", existing);
	}

	private static boolean isNoOverlapViolation(Throwable ex) {
		for (Throwable t = ex; t != null; t = t.getCause()) {
			if (t instanceof java.sql.SQLException sql && "23P01".equals(sql.getSQLState())
					&& String.valueOf(sql.getMessage()).contains(NO_OVERLAP_CONSTRAINT)) {
				return true;
			}
		}
		return false;
	}

}
