/**
 * Slot engine: computes the free start times for a barber on a date (C3, BR2–BR6), and for
 * "any available" the free start times across barbers with the barber each one is assigned to
 * ({@link com.salon.appointment_api.scheduling.AnyAvailableBarber}, C2, BR8).
 *
 * <p>Holds no state. Backlog items 2.4 and 2.5 are pure domain logic that takes its inputs as
 * plain records. The adapters that read them from {@code staff}, {@code catalog} and {@code salon}
 * ({@code salon.Salons}, available since 0.2) are not wired yet; {@code allowedDependencies} is
 * widened when they are, at the latest with booking (2.6) (see docs/architecture/modules.md). Existing appointments are read through
 * {@link com.salon.appointment_api.scheduling.OccupiedIntervals}, a port that {@code booking}
 * implements.
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Scheduling",
		allowedDependencies = {}
)
package com.salon.appointment_api.scheduling;
