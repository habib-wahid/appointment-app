package com.salon.appointment_api.scheduling;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

/**
 * Everything the slot engine needs to find a barber's free start times on one date.
 *
 * @param date            the date, in the salon's zone
 * @param zone            the salon's time zone (Asia/Dhaka in phase 1), from the salon settings
 * @param salon           the salon's opening hours and holiday flag for that date
 * @param barber          the barber's working hours, off day, leave, time blocks and occupied intervals
 * @param serviceDuration total duration of all services in the appointment
 * @param rules           BR3–BR6 values from the salon settings
 * @param bookedBy        who is booking; decides whether minimum notice (BR6) applies
 */
public record SlotQuery(
		LocalDate date,
		ZoneId zone,
		SalonDay salon,
		BarberDay barber,
		Duration serviceDuration,
		SlotRules rules,
		BookingActor bookedBy) {

	public SlotQuery {
		Objects.requireNonNull(date, "date");
		Objects.requireNonNull(zone, "zone");
		Objects.requireNonNull(salon, "salon");
		Objects.requireNonNull(barber, "barber");
		Objects.requireNonNull(serviceDuration, "serviceDuration");
		Objects.requireNonNull(rules, "rules");
		Objects.requireNonNull(bookedBy, "bookedBy");
		if (serviceDuration.isNegative() || serviceDuration.isZero()) {
			throw new IllegalArgumentException("Service duration must be positive: " + serviceDuration);
		}
	}

}
