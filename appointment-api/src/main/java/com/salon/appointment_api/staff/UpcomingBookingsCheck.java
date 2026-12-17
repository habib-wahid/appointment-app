package com.salon.appointment_api.staff;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Port: which of a barber's bookings that are still to happen fall on given dates. {@code staff}
 * owns it and asks it before saving new leave (A2); {@code booking} implements it.
 *
 * <p>TODO(2.6): {@code booking} provides the real implementation: appointments that still hold
 * the barber's time and have not finished (status BOOKED, and ARRIVED for a customer in the
 * chair) whose start, in the salon's zone, falls on {@code firstDate..lastDate}. Until then no
 * bean exists and {@link #NONE} is used, because there are no bookings yet. Also for 2.6: the
 * check and the leave insert race with a concurrent booking; serialize on the barber row
 * (booking takes {@code FOR SHARE} on {@code barber}, the leave update a write lock).
 */
public interface UpcomingBookingsCheck {

	/** Used while no module implements the port: there are no bookings before backlog 2.6. */
	UpcomingBookingsCheck NONE = (barberId, firstDate, lastDate) -> List.of();

	/**
	 * @param barberId  the barber
	 * @param firstDate first date, inclusive, in the salon's zone
	 * @param lastDate  last date, inclusive, in the salon's zone
	 * @return the bookings in the way, sorted by start; empty when none
	 */
	List<ConflictingBooking> upcomingBookings(UUID barberId, LocalDate firstDate, LocalDate lastDate);

}
