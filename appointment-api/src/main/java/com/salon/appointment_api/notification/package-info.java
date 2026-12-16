/**
 * Notification module: confirmation and reminder SMS (N1, N2, SMS part of C5).
 * <p>
 * Public API: {@link com.salon.appointment_api.notification.BookingNotifications},
 * {@link com.salon.appointment_api.notification.AppointmentDetails} and
 * {@link com.salon.appointment_api.notification.SmsLanguage}.
 * <p>
 * In phase 1 there is no real SMS gateway: the default sender only logs (backlog 3.1; the real
 * gateway is 3.3, deferred). The module depends on no other business module. Once {@code booking}
 * publishes {@code AppointmentBooked}, {@code AppointmentRescheduled} and {@code AppointmentCancelled}
 * (backlog 2.6, 2.9), listeners in this module react to them and call {@link
 * com.salon.appointment_api.notification.BookingNotifications}; other modules should not send SMS by
 * calling it directly.
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Notification",
		allowedDependencies = {}
)
package com.salon.appointment_api.notification;
