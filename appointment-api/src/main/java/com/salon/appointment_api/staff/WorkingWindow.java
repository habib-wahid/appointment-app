package com.salon.appointment_api.staff;

import java.time.LocalTime;
import java.util.Objects;

/**
 * One window of a barber's working hours on a date: half-open {@code [start, end)} wall-clock
 * time in the salon's zone. Maps one-to-one onto {@code scheduling.TimeRange}.
 */
public record WorkingWindow(LocalTime start, LocalTime end) {

	public WorkingWindow {
		Objects.requireNonNull(start, "start");
		Objects.requireNonNull(end, "end");
		if (!end.isAfter(start)) {
			throw new IllegalArgumentException("Working window must end after it starts: " + start + "–" + end);
		}
	}

}
