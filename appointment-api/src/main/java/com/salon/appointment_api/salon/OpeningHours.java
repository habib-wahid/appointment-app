package com.salon.appointment_api.salon;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Objects;

/**
 * When the salon is open on one weekday, in the salon's zone. Only open days have an entry.
 *
 * @param day   the weekday
 * @param open  opening time
 * @param close closing time, after {@code open} (same day)
 */
public record OpeningHours(DayOfWeek day, LocalTime open, LocalTime close) {

	public OpeningHours {
		Objects.requireNonNull(day, "day");
		Objects.requireNonNull(open, "open");
		Objects.requireNonNull(close, "close");
		if (!close.isAfter(open)) {
			throw new IllegalArgumentException("Closing time must be after opening time on " + day);
		}
	}

}
