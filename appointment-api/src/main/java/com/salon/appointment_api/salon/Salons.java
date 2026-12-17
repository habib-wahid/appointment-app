package com.salon.appointment_api.salon;

/**
 * Read access to the salon for other modules. Phase 1 has one salon, chosen by the
 * {@code salon.id} property.
 */
public interface Salons {

	/** The current salon's profile, opening hours, holidays and rule values, read fresh each call. */
	SalonSettings current();

}
