package com.salon.appointment_api.scheduling;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * The time an existing appointment takes from its barber, half-open {@code [start, end)} in UTC.
 * Per BR4 it covers the total service duration <em>plus</em> the buffer:
 * {@code [start, start + duration + buffer)}. This is the same interval the database exclusion
 * constraint checks (BR1).
 */
public record OccupiedInterval(Instant start, Instant end) {

	public OccupiedInterval {
		Objects.requireNonNull(start, "start");
		Objects.requireNonNull(end, "end");
		if (!end.isAfter(start)) {
			throw new IllegalArgumentException("Occupied interval must end after it starts: " + start + "–" + end);
		}
	}

	/** BR4: {@code [start, start + totalServiceDuration + buffer)}. */
	public static OccupiedInterval of(Instant start, Duration totalServiceDuration, Duration buffer) {
		return new OccupiedInterval(start, start.plus(totalServiceDuration).plus(buffer));
	}

	boolean overlaps(Instant otherStart, Instant otherEnd) {
		return start.isBefore(otherEnd) && otherStart.isBefore(end);
	}

}
