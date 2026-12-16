package com.salon.appointment_api.scheduling;

import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * A free start time for "any available", with the barber BR8 assigns to it.
 *
 * @param start    the start time, in the salon's zone
 * @param barberId the first free barber for that start (BR8)
 */
public record AssignedSlot(ZonedDateTime start, UUID barberId) {

	public AssignedSlot {
		Objects.requireNonNull(start, "start");
		Objects.requireNonNull(barberId, "barberId");
	}

}
