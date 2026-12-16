/**
 * Slot engine: computes the free start times for a barber on a date (C3, BR2–BR6), and for
 * "any available" the free start times across barbers with the barber each one is assigned to
 * ({@link com.salon.appointment_api.scheduling.AnyAvailableBarber}, C2, BR8).
 *
 * <p>Holds no state. Backlog items 2.4 and 2.5 are pure domain logic that takes its inputs as
 * plain records; adapters that read them from {@code staff}, {@code catalog} and {@code salon} come with
 * backlog items 2.1, 2.2/2.3 and 0.2, and {@code allowedDependencies} will be widened then
 * (see docs/architecture/modules.md). Existing appointments are read through
 * {@link com.salon.appointment_api.scheduling.OccupiedIntervals}, a port that {@code booking}
 * implements.
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Scheduling",
		allowedDependencies = {}
)
package com.salon.appointment_api.scheduling;
