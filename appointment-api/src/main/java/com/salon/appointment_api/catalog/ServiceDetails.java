package com.salon.appointment_api.catalog;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

/**
 * A service as other modules see it.
 *
 * @param price    BDT, scale 2
 * @param duration the service's own duration, without the buffer (BR4 adds that)
 * @param active   false once the owner disables it; customers cannot book it (A1)
 */
public record ServiceDetails(
		UUID id,
		UUID salonId,
		LocalizedName name,
		BigDecimal price,
		Duration duration,
		boolean active) {
}
