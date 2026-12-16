package com.salon.appointment_api.notification;

import java.time.Instant;
import java.util.Objects;

/**
 * What an SMS about one appointment needs to say. A plain record so that {@code booking} events can be
 * mapped onto it without this module depending on {@code booking}.
 *
 * @param bookingCode   the booking code shown on screen (C5)
 * @param customerPhone recipient phone number, as entered by the customer
 * @param serviceName   service name(s), already joined for display
 * @param barberName    the barber's display name
 * @param startsAt      appointment start (UTC); shown in the salon's zone
 * @param manageLink    cancel/reschedule link (C6); may be {@code null} for a cancellation message
 */
public record AppointmentDetails(
		String bookingCode,
		String customerPhone,
		String serviceName,
		String barberName,
		Instant startsAt,
		String manageLink) {

	public AppointmentDetails {
		Objects.requireNonNull(bookingCode, "bookingCode");
		Objects.requireNonNull(customerPhone, "customerPhone");
		Objects.requireNonNull(startsAt, "startsAt");
	}

}
