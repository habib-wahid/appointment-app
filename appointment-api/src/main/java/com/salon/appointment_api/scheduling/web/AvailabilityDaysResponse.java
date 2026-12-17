package com.salon.appointment_api.scheduling.web;

import java.time.LocalDate;
import java.util.List;

import com.salon.appointment_api.scheduling.DayState;

/** {@code GET /api/public/availability/days}: every date of the booking window (BR5), ascending. */
record AvailabilityDaysResponse(List<Day> days) {

	record Day(LocalDate date, DayState state) {
	}

}
