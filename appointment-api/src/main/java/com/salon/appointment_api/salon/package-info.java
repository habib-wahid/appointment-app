/**
 * Salon profile, time zone, opening hours, holidays and the owner-configurable rule values
 * (A3, BR3–BR7, BR10, BR11). Other modules read them through {@link com.salon.appointment_api.salon.Salons};
 * the tables and entities in {@code internal} are private to this module.
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Salon",
		allowedDependencies = { "shared" }
)
package com.salon.appointment_api.salon;
