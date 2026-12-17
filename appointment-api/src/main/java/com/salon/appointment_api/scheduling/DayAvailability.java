package com.salon.appointment_api.scheduling;

import java.time.LocalDate;
import java.util.Objects;

/**
 * One date of the booking window (BR5) and whether it can have free start times.
 *
 * @param date  the date, in the salon's zone
 * @param state open, closed (salon) or off (barber)
 */
public record DayAvailability(LocalDate date, DayState state) {

	public DayAvailability {
		Objects.requireNonNull(date, "date");
		Objects.requireNonNull(state, "state");
	}

}
