package com.salon.appointment_api.staff;

import java.time.Instant;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

/**
 * A booking that stands in the way of new leave (and later of a time block). Sent to the owner
 * in the {@code bookings} list of the 409 so the screen can name it.
 *
 * @param id           the appointment id
 * @param code         the booking code the customer has
 * @param start        when it starts (UTC)
 * @param customerName the customer's name; null for an anonymous walk-in
 */
public record ConflictingBooking(UUID id, String code, Instant start, @Nullable String customerName) {
}
