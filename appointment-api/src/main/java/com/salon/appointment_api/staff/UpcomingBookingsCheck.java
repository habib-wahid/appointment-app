package com.salon.appointment_api.staff;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Port: which of a barber's bookings that are still to happen stand in the way of a schedule
 * change. {@code staff} owns it and asks it before saving new leave (A2) or a time block (A7);
 * {@code booking} implements it.
 *
 * <p>TODO(2.6): {@code booking} provides the real implementation. "Bookings" are appointments with
 * status BOOKED or ARRIVED, whatever their time (no {@code now} filter: a BOOKED appointment whose
 * start has passed but is not yet marked NoShow still counts). COMPLETED, CANCELLED and NO_SHOW
 * do not. Until then no bean exists and {@link #NONE} is used, because there are no bookings yet.
 * Also for 2.6: the check and the leave or block insert race with a concurrent booking. Serialize
 * on the barber row through staff's public API, never by SQL on staff's tables: add a method such
 * as {@code Barbers.lockForBooking(salonId, barberId)} (a {@code PESSIMISTIC_READ} query) that
 * booking calls inside its transaction. The block insert already takes the write lock
 * ({@code BarberRepository.lockByIdAndSalonId}); the leave update must take it too.
 */
public interface UpcomingBookingsCheck {

	/** Used while no module implements the port: there are no bookings before backlog 2.6. */
	UpcomingBookingsCheck NONE = new UpcomingBookingsCheck() {

		@Override
		public List<ConflictingBooking> upcomingBookings(UUID barberId, LocalDate firstDate, LocalDate lastDate) {
			return List.of();
		}

		@Override
		public List<ConflictingBooking> bookingsOverlapping(UUID barberId, Instant start, Instant end) {
			return List.of();
		}

	};

	/**
	 * Bookings whose start, in the salon's zone, falls on {@code firstDate..lastDate} (new leave).
	 *
	 * @param barberId  the barber
	 * @param firstDate first date, inclusive, in the salon's zone
	 * @param lastDate  last date, inclusive, in the salon's zone
	 * @return the bookings in the way, sorted by start; empty when none
	 */
	List<ConflictingBooking> upcomingBookings(UUID barberId, LocalDate firstDate, LocalDate lastDate);

	/**
	 * Bookings whose occupied interval (service duration plus buffer, BR4, the same interval the
	 * BR1 constraint uses) overlaps the half-open range {@code [start, end)} (a new time block).
	 * Touching is not overlapping.
	 *
	 * @param barberId the barber
	 * @param start    start of the range, inclusive
	 * @param end      end of the range, exclusive
	 * @return the bookings in the way, sorted by start; empty when none
	 */
	List<ConflictingBooking> bookingsOverlapping(UUID barberId, Instant start, Instant end);

}
