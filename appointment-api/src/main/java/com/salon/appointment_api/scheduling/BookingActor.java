package com.salon.appointment_api.scheduling;

/**
 * Who is making the booking. Decides whether minimum notice (BR6) applies.
 */
public enum BookingActor {

	/** The customer, booking or rescheduling online. Minimum notice (BR6) applies. */
	CUSTOMER,

	/**
	 * The owner, entering a walk-in or phone booking. Exempt from minimum notice (BR6) but follows
	 * every other slot rule (BR9). A start time that has already passed is still never free.
	 */
	OWNER

}
