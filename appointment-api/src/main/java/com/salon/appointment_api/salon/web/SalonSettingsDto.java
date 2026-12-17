package com.salon.appointment_api.salon.web;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import com.salon.appointment_api.salon.SalonRules;
import com.salon.appointment_api.salon.SalonSettings;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body and response of {@code GET/PUT /api/admin/settings} (A3). Mirrors {@code SalonSettings}
 * in appointment-web/src/lib/api/types.ts. PUT replaces everything, so every field is required.
 * The ranges are input limits for the owner's form, not rule values.
 */
public record SalonSettingsDto(
		@NotNull @Size(min = 7, max = 7, message = "must list each day of the week once") List<@NotNull @Valid DayHoursDto> openingHours,
		@NotNull @Size(max = 366) List<@NotNull LocalDate> holidays,
		@NotNull Integer slotIntervalMin,
		@NotNull @Min(0) @Max(60) Integer bufferMin,
		@NotNull @Min(1) @Max(60) Integer bookingWindowDays,
		@NotNull @Min(0) @Max(1440) Integer minNoticeMin,
		@NotNull @Min(0) @Max(2880) Integer cancelCutoffMin,
		@NotNull @Min(1) @Max(10) Integer maxUpcomingPerPhone,
		@NotNull @Min(0) @Max(120) Integer noShowGraceMin) {

	static SalonSettingsDto from(SalonSettings settings) {
		SalonRules rules = settings.rules();
		return new SalonSettingsDto(week(settings), List.copyOf(settings.holidays()),
				minutes(rules.slotInterval()), minutes(rules.buffer()), rules.bookingWindowDays(),
				minutes(rules.minimumNotice()), minutes(rules.cancelCutoff()), rules.maxUpcomingPerPhone(),
				minutes(rules.noShowGrace()));
	}

	/** All seven days, Saturday first; closed days have null times. */
	static List<DayHoursDto> week(SalonSettings settings) {
		return Arrays.stream(DayOfWeek.values())
			.sorted(SalonSettings.WEEK_ORDER)
			.map(day -> settings.hoursOn(day).map(DayHoursDto::open).orElseGet(() -> DayHoursDto.closed(day)))
			.toList();
	}

	/** The domain value. Call only after {@link SettingsInputCheck} passed. */
	SalonRules toRules() {
		return new SalonRules(Duration.ofMinutes(slotIntervalMin), Duration.ofMinutes(bufferMin), bookingWindowDays,
				Duration.ofMinutes(minNoticeMin), Duration.ofMinutes(cancelCutoffMin), maxUpcomingPerPhone,
				Duration.ofMinutes(noShowGraceMin));
	}

	private static int minutes(Duration duration) {
		return Math.toIntExact(duration.toMinutes());
	}

}
