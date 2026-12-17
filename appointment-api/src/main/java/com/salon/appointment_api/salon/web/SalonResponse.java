package com.salon.appointment_api.salon.web;

import java.util.List;

import com.salon.appointment_api.salon.SalonSettings;

/**
 * {@code GET /api/public/salon}. Mirrors {@code Salon} in appointment-web/src/lib/api/types.ts.
 * Only what the customer pages show; owner-only values (BR10, BR11, buffer) stay out.
 */
public record SalonResponse(String name, String phone, String timezone, List<DayHoursDto> openingHours,
		int bookingWindowDays, int minNoticeMin, int cancelCutoffMin) {

	static SalonResponse from(SalonSettings settings) {
		return new SalonResponse(settings.name(), settings.phone(), settings.zone().getId(),
				SalonSettingsDto.week(settings), settings.rules().bookingWindowDays(),
				Math.toIntExact(settings.rules().minimumNotice().toMinutes()),
				Math.toIntExact(settings.rules().cancelCutoff().toMinutes()));
	}

}
