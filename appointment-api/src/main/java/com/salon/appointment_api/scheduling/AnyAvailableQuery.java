package com.salon.appointment_api.scheduling;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * Everything "any available" (C2, BR8) needs: the same inputs as {@link SlotQuery}, but with a list
 * of candidate barbers instead of one barber.
 *
 * @param date            the date, in the salon's zone
 * @param zone            the salon's time zone, from the salon settings
 * @param salon           the salon's opening hours and holiday flag for that date
 * @param barbers         the candidate barbers, in BR8 order: when several are free for a start time,
 *                        the first one in this list is assigned. The caller decides the order and
 *                        must keep it stable (for example the salon's barber list order). A barber
 *                        may appear only once. Pass only barbers who take bookings (active);
 *                        this class does not filter them.
 * @param serviceDuration total duration of all services in the appointment
 * @param rules           BR3–BR6 values from the salon settings
 * @param bookedBy        who is booking; decides whether minimum notice (BR6) applies
 */
public record AnyAvailableQuery(
		LocalDate date,
		ZoneId zone,
		SalonDay salon,
		List<CandidateBarber> barbers,
		Duration serviceDuration,
		SlotRules rules,
		BookingActor bookedBy) {

	public AnyAvailableQuery {
		Objects.requireNonNull(date, "date");
		Objects.requireNonNull(zone, "zone");
		Objects.requireNonNull(salon, "salon");
		barbers = List.copyOf(Objects.requireNonNull(barbers, "barbers"));
		Objects.requireNonNull(serviceDuration, "serviceDuration");
		Objects.requireNonNull(rules, "rules");
		Objects.requireNonNull(bookedBy, "bookedBy");
		if (serviceDuration.isNegative() || serviceDuration.isZero()) {
			throw new IllegalArgumentException("Service duration must be positive: " + serviceDuration);
		}
		var seen = new HashSet<>();
		for (CandidateBarber barber : barbers) {
			if (!seen.add(barber.barberId())) {
				throw new IllegalArgumentException("Barber listed more than once: " + barber.barberId());
			}
		}
	}

	/** The single-barber query the slot engine checks for {@code barber}. */
	SlotQuery forBarber(CandidateBarber barber) {
		return new SlotQuery(date, zone, salon, barber.day(), serviceDuration, rules, bookedBy);
	}

}
