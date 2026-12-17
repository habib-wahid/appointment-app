package com.salon.appointment_api.scheduling.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** {@code GET /api/public/availability}: the free start times of one day, ascending. */
record AvailabilityResponse(LocalDate date, List<Slot> slots) {

	record Slot(Instant start) {
	}

}
