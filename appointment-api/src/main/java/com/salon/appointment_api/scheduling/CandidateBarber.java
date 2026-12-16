package com.salon.appointment_api.scheduling;

import java.util.Objects;
import java.util.UUID;

/**
 * One barber who may be assigned when the customer picks "any available" (C2, BR8).
 *
 * @param barberId the barber's id
 * @param day      the barber's schedule and existing appointments for the query date
 */
public record CandidateBarber(UUID barberId, BarberDay day) {

	public CandidateBarber {
		Objects.requireNonNull(barberId, "barberId");
		Objects.requireNonNull(day, "day");
	}

}
