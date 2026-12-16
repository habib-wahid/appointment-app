package com.salon.appointment_api.scheduling;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Port that {@code scheduling} owns and {@code booking} implements, so scheduling can read
 * existing appointments without depending on booking (see docs/architecture/modules.md).
 */
public interface OccupiedIntervals {

	/**
	 * Returns the occupied intervals of the barber's appointments that overlap {@code [from, to)}.
	 * Only appointments in BOOKED, ARRIVED or COMPLETED count; CANCELLED and NO_SHOW do not.
	 * Each interval is {@code [start, start + total service duration + buffer)} (BR4), with the
	 * buffer that was in force when the appointment was booked.
	 */
	List<OccupiedInterval> forBarber(UUID salonId, UUID barberId, Instant from, Instant to);

}
