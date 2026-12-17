package com.salon.appointment_api.staff.web;

import java.time.DayOfWeek;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;

/** One working window: {@code {"day": "MONDAY", "start": "10:00", "end": "18:00"}}. */
public record WorkingHoursDto(
		@NotNull DayOfWeek day,
		@NotNull @JsonFormat(pattern = "HH:mm") LocalTime start,
		@NotNull @JsonFormat(pattern = "HH:mm") LocalTime end) {
}
