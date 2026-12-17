/**
 * Barbers, their weekly working hours, weekly off day and leave (A2, backlog 2.2). Time blocks
 * (A7) come with backlog 2.3.
 *
 * <p>Public API for other modules: {@link com.salon.appointment_api.staff.Barbers}
 * ({@code activeInOrder} for the barber list and the "any available" order, BR8;
 * {@code schedule} for one barber's day, BR2). Leave that would hit existing bookings is refused
 * through {@link com.salon.appointment_api.staff.UpcomingBookingsCheck}, a port this module
 * owns and {@code booking} will implement (backlog 2.6).
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Staff",
		allowedDependencies = { "shared" }
)
package com.salon.appointment_api.staff;
