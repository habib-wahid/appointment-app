package com.salon.appointment_api.scheduling;

import java.util.List;
import java.util.Objects;

/**
 * The salon's opening hours for one date.
 *
 * @param openingHours the salon's opening hours for that weekday; empty if it is closed that weekday
 * @param holiday      the date is a salon holiday, so the salon is closed all day
 */
public record SalonDay(List<TimeRange> openingHours, boolean holiday) {

	public SalonDay {
		openingHours = List.copyOf(Objects.requireNonNull(openingHours, "openingHours"));
	}

	boolean isOpen() {
		return !holiday && !openingHours.isEmpty();
	}

}
