package com.salon.appointment_api.scheduling;

/** Whether a date in the booking window can have free start times (C3). */
public enum DayState {

	/** The salon is open and the barber (or, for "any available", at least one barber) works. */
	OPEN,

	/** The salon is closed: no opening hours that weekday, or a holiday. */
	CLOSED,

	/** The salon is open but the barber does not work: weekly off day, leave or no hours. */
	OFF

}
