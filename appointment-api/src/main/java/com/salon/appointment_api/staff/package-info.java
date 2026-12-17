/**
 * Barbers, their weekly working hours, weekly off day and leave (A2, backlog 2.2), and time
 * blocks (A7, backlog 2.3).
 *
 * <p>Public API for other modules: {@link com.salon.appointment_api.staff.Barbers}
 * ({@code activeInOrder} for the barber list and the "any available" order, BR8;
 * {@code schedule} for one barber's day including its time blocks, BR2). Leave or a time block
 * that would hit existing bookings is refused through
 * {@link com.salon.appointment_api.staff.UpcomingBookingsCheck}, a port this module owns and
 * {@code booking} will implement (backlog 2.6).
 *
 * <p>Depends on {@code salon} for the salon's zone: the block API takes instants and stores
 * wall-clock times per date.
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Staff",
		allowedDependencies = { "shared", "salon" }
)
package com.salon.appointment_api.staff;
