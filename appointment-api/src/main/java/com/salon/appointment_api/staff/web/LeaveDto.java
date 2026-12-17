package com.salon.appointment_api.staff.web;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

/** Leave from {@code start} to {@code end}, both inclusive: {@code {"start": "2026-12-20", "end": "2026-12-20"}}. */
public record LeaveDto(@NotNull LocalDate start, @NotNull LocalDate end) {
}
