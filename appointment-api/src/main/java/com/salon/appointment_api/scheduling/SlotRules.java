package com.salon.appointment_api.scheduling;

import java.time.Duration;
import java.util.Objects;

/**
 * The owner-configurable rule values the slot engine needs. Callers fill these from the salon
 * settings; they are never hard-coded (see CLAUDE.md, rule 4).
 *
 * @param slotInterval      BR3: spacing between start times (15 or 30 min); the grid is anchored at
 *                          local midnight, so start times fall on multiples of it
 * @param buffer            BR4: gap after each appointment before the next may start
 * @param bookingWindowDays BR5: the last bookable date is the salon's local "today" plus this many days
 * @param minimumNotice     BR6: how long before start an online (customer) booking is still allowed
 */
public record SlotRules(Duration slotInterval, Duration buffer, int bookingWindowDays, Duration minimumNotice) {

	public SlotRules {
		Objects.requireNonNull(slotInterval, "slotInterval");
		Objects.requireNonNull(buffer, "buffer");
		Objects.requireNonNull(minimumNotice, "minimumNotice");
		if (slotInterval.isNegative() || slotInterval.isZero()) {
			throw new IllegalArgumentException("Slot interval must be positive: " + slotInterval);
		}
		if (buffer.isNegative()) {
			throw new IllegalArgumentException("Buffer must not be negative: " + buffer);
		}
		if (bookingWindowDays < 0) {
			throw new IllegalArgumentException("Booking window must not be negative: " + bookingWindowDays);
		}
		if (minimumNotice.isNegative()) {
			throw new IllegalArgumentException("Minimum notice must not be negative: " + minimumNotice);
		}
	}

}
