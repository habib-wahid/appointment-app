package com.salon.appointment_api.staff.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.salon.appointment_api.shared.ApiException;
import com.salon.appointment_api.staff.ConflictingBooking;
import com.salon.appointment_api.staff.UpcomingBookingsCheck;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The owner's barber screens (A2): list, read and edit a barber. */
@Service
@Transactional
public class BarberManagement {

	/** {@code ProblemDetail.code} of the 409 when new leave falls on existing bookings. */
	public static final String LEAVE_CLASH = "LEAVE_CLASHES_WITH_BOOKINGS";

	private final BarberRepository repository;

	private final ObjectProvider<UpcomingBookingsCheck> upcomingBookings;

	BarberManagement(BarberRepository repository, ObjectProvider<UpcomingBookingsCheck> upcomingBookings) {
		this.repository = repository;
		this.upcomingBookings = upcomingBookings;
	}

	/** All barbers of the salon, inactive included, in list order (display order, then id). */
	@Transactional(readOnly = true)
	public List<BarberDetails> all(UUID salonId) {
		return repository.findBySalonIdOrderByDisplayOrderAscIdAsc(salonId).stream().map(BarberDetails::of).toList();
	}

	@Transactional(readOnly = true)
	public BarberDetails get(UUID salonId, UUID barberId) {
		return BarberDetails.of(find(salonId, barberId));
	}

	/**
	 * Replaces the barber's name, active flag, display order, weekly hours, off day and leave.
	 * Refuses (409 {@value #LEAVE_CLASH}, listing them) leave that would fall on bookings.
	 */
	public BarberDetails update(UUID salonId, UUID barberId, BarberChange change) {
		ScheduleValidator.validate(change);
		Barber barber = find(salonId, barberId);
		List<ConflictingBooking> clashes = bookingsOnNewLeave(barber, change);
		if (!clashes.isEmpty()) {
			throw new ApiException(HttpStatus.CONFLICT, LEAVE_CLASH, clashes.size() == 1
					? "1 booking falls on the new leave. Move it to another barber or cancel it first."
					: clashes.size() + " bookings fall on the new leave. Move them to another barber or cancel them first.")
				.with("bookings", clashes);
		}
		barber.update(change);
		repository.flush();
		return BarberDetails.of(barber);
	}

	/** Only leave ranges that are new are checked: existing leave already kept bookings out. */
	private List<ConflictingBooking> bookingsOnNewLeave(Barber barber, BarberChange change) {
		UpcomingBookingsCheck check = upcomingBookings.getIfAvailable(() -> UpcomingBookingsCheck.NONE);
		List<ConflictingBooking> clashes = new ArrayList<>();
		change.leave().stream()
			.filter(l -> !barber.getLeave().contains(l))
			.sorted(Comparator.comparing(Leave::start))
			.forEach(l -> clashes.addAll(check.upcomingBookings(barber.getId(), l.start(), l.end())));
		return clashes.stream().distinct().sorted(Comparator.comparing(ConflictingBooking::start)).toList();
	}

	private Barber find(UUID salonId, UUID barberId) {
		return repository.findByIdAndSalonId(barberId, salonId)
			.orElseThrow(() -> ApiException.notFound("No barber with id " + barberId + "."));
	}

}
