/**
 * Slot engine: computes the free start times for a barber on a date (C3, BR2–BR6), and for
 * "any available" the free start times across barbers with the barber each one is assigned to
 * ({@link com.salon.appointment_api.scheduling.AnyAvailableBarber}, C2, BR8).
 *
 * <p>Holds no state. {@link com.salon.appointment_api.scheduling.SlotEngine} and
 * {@link com.salon.appointment_api.scheduling.AnyAvailableBarber} are pure domain logic (2.4, 2.5).
 * {@link com.salon.appointment_api.scheduling.Availability} (2.6) is the public API: it reads their
 * inputs from {@code salon} (settings), {@code staff} (schedules, BR8 order) and existing
 * appointments through {@link com.salon.appointment_api.scheduling.OccupiedIntervals}, a port that
 * {@code booking} implements. {@code catalog} is used by the public availability endpoints to
 * resolve the service's duration.
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Scheduling",
		allowedDependencies = { "shared", "salon", "staff", "catalog" }
)
package com.salon.appointment_api.scheduling;
