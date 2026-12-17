package com.salon.appointment_api.staff.internal;

import java.util.ArrayList;
import java.util.List;

import com.salon.appointment_api.shared.ApiException;

import org.springframework.http.HttpStatus;

/**
 * Checks a barber edit that bean validation cannot: windows end after they start and do not
 * overlap on one day, nothing is scheduled on the weekly off day, and leave ranges are in
 * order and do not overlap. Fails with 400 {@code VALIDATION_FAILED} and {@code errors[]}.
 */
final class ScheduleValidator {

	record FieldErrorItem(String field, String message) {
	}

	private ScheduleValidator() {
	}

	static void validate(BarberChange change) {
		List<FieldErrorItem> errors = new ArrayList<>();
		List<WorkingHours> hours = change.weeklyHours();
		for (int i = 0; i < hours.size(); i++) {
			WorkingHours h = hours.get(i);
			if (!h.end().isAfter(h.start())) {
				errors.add(new FieldErrorItem("weeklyHours[" + i + "].end", "must be after start"));
				continue;
			}
			if (h.day() == change.offDay()) {
				errors.add(new FieldErrorItem("weeklyHours[" + i + "].day", "is the weekly off day"));
			}
			for (int j = 0; j < i; j++) {
				WorkingHours earlier = hours.get(j);
				if (earlier.end().isAfter(earlier.start()) && h.overlaps(earlier)) {
					errors.add(new FieldErrorItem("weeklyHours[" + i + "]",
							"overlaps weeklyHours[" + j + "] on the same day"));
					break;
				}
			}
		}
		List<Leave> leave = change.leave();
		for (int i = 0; i < leave.size(); i++) {
			Leave l = leave.get(i);
			if (l.end().isBefore(l.start())) {
				errors.add(new FieldErrorItem("leave[" + i + "].end", "must not be before start"));
				continue;
			}
			for (int j = 0; j < i; j++) {
				Leave earlier = leave.get(j);
				if (!earlier.end().isBefore(earlier.start()) && l.overlaps(earlier)) {
					errors.add(new FieldErrorItem("leave[" + i + "]", "overlaps leave[" + j + "]"));
					break;
				}
			}
		}
		if (!errors.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "The request has invalid fields.")
				.with("errors", errors);
		}
	}

}
