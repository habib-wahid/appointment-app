package com.salon.appointment_api.salon;

import java.time.Duration;
import java.util.Objects;

/**
 * The owner-configurable rule values. Defaults are seeded in {@code V2__salon.sql}; they are never
 * hard-coded anywhere else (CLAUDE.md rule 4).
 *
 * @param slotInterval        BR3: spacing between start times, 15 or 30 minutes
 * @param buffer              BR4: gap after each appointment
 * @param bookingWindowDays   BR5: how many days ahead customers can book
 * @param minimumNotice       BR6: how long before start an online booking is still allowed
 * @param cancelCutoff        BR7: how long before start a customer can still cancel or reschedule
 * @param maxUpcomingPerPhone BR10: max upcoming bookings per phone number
 * @param noShowGrace         BR11: how long after start a booking not marked Arrived can be marked No-show
 */
public record SalonRules(Duration slotInterval, Duration buffer, int bookingWindowDays, Duration minimumNotice,
		Duration cancelCutoff, int maxUpcomingPerPhone, Duration noShowGrace) {

	public SalonRules {
		Objects.requireNonNull(slotInterval, "slotInterval");
		Objects.requireNonNull(buffer, "buffer");
		Objects.requireNonNull(minimumNotice, "minimumNotice");
		Objects.requireNonNull(cancelCutoff, "cancelCutoff");
		Objects.requireNonNull(noShowGrace, "noShowGrace");
		if (!slotInterval.equals(Duration.ofMinutes(15)) && !slotInterval.equals(Duration.ofMinutes(30))) {
			throw new IllegalArgumentException("Slot interval must be 15 or 30 minutes: " + slotInterval);
		}
		requireNotNegative(buffer, "buffer");
		requireNotNegative(minimumNotice, "minimumNotice");
		requireNotNegative(cancelCutoff, "cancelCutoff");
		requireNotNegative(noShowGrace, "noShowGrace");
		if (bookingWindowDays < 1) {
			throw new IllegalArgumentException("Booking window must be at least 1 day: " + bookingWindowDays);
		}
		if (maxUpcomingPerPhone < 1) {
			throw new IllegalArgumentException("Max upcoming bookings per phone must be at least 1: "
					+ maxUpcomingPerPhone);
		}
	}

	private static void requireNotNegative(Duration value, String name) {
		if (value.isNegative()) {
			throw new IllegalArgumentException(name + " must not be negative: " + value);
		}
	}

}
