package com.salon.appointment_api.staff;

import java.time.LocalTime;
import java.util.Objects;

/**
 * One time block of a barber on a date (A7): half-open {@code [start, end)} wall-clock time in
 * the salon's zone during which the barber takes no bookings. Maps one-to-one onto
 * {@code scheduling.TimeRange} for {@code BarberDay.timeBlocks} (BR2).
 */
public record BlockedWindow(LocalTime start, LocalTime end) {

	public BlockedWindow {
		Objects.requireNonNull(start, "start");
		Objects.requireNonNull(end, "end");
		if (!end.isAfter(start)) {
			throw new IllegalArgumentException("Time block must end after it starts: " + start + "–" + end);
		}
	}

}
