package com.salon.appointment_api.scheduling;

import java.time.LocalTime;
import java.util.Objects;

/**
 * A half-open range {@code [start, end)} of wall-clock time on one date in the salon's zone.
 * Used for opening hours, working hours and time blocks. Ranges that cross midnight are not
 * supported: {@code end} must be after {@code start}.
 */
public record TimeRange(LocalTime start, LocalTime end) {

	public TimeRange {
		Objects.requireNonNull(start, "start");
		Objects.requireNonNull(end, "end");
		if (!end.isAfter(start)) {
			throw new IllegalArgumentException("Time range must end after it starts: " + start + "–" + end);
		}
	}

}
