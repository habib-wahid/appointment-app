package com.salon.appointment_api.salon.web;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.salon.appointment_api.shared.ApiException;
import com.salon.appointment_api.shared.ProblemProperties;
import com.salon.appointment_api.shared.web.ApiExceptionHandler.FieldErrorItem;

import org.springframework.http.HttpStatus;

/**
 * Checks on {@link SalonSettingsDto} that bean validation cannot express. Runs after bean
 * validation passed, and reports problems in the same 400 {@code VALIDATION_FAILED} shape.
 */
final class SettingsInputCheck {

	private SettingsInputCheck() {
	}

	static void check(SalonSettingsDto input) {
		List<FieldErrorItem> errors = new ArrayList<>();

		if (input.slotIntervalMin() != 15 && input.slotIntervalMin() != 30) {
			errors.add(new FieldErrorItem("slotIntervalMin", "must be 15 or 30"));
		}

		Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
		for (int i = 0; i < input.openingHours().size(); i++) {
			DayHoursDto hours = input.openingHours().get(i);
			String path = "openingHours[" + i + "]";
			days.add(hours.day());
			if (hours.isClosed()) {
				continue;
			}
			if (hours.open() == null || hours.close() == null) {
				errors.add(new FieldErrorItem(path, "open and close must both be set, or both be null for a closed day"));
			}
			else if (!LocalTime.parse(hours.close()).isAfter(LocalTime.parse(hours.open()))) {
				errors.add(new FieldErrorItem(path + ".close", "must be after the opening time"));
			}
		}
		if (days.size() != DayOfWeek.values().length) {
			errors.add(new FieldErrorItem("openingHours", "must list each day of the week once"));
		}

		if (new HashSet<>(input.holidays()).size() != input.holidays().size()) {
			errors.add(new FieldErrorItem("holidays", "must not list a date twice"));
		}

		if (!errors.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "The request has invalid fields.")
				.with(ProblemProperties.ERRORS, errors);
		}
	}

}
