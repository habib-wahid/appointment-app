package com.salon.appointment_api.salon.web;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Optional;

import com.salon.appointment_api.salon.OpeningHours;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Opening hours for one weekday, {@code "HH:mm"} in the salon's zone. {@code open} and
 * {@code close} are both null when the salon is closed that day (api.md: {@code DayHours}).
 */
public record DayHoursDto(
		@NotNull DayOfWeek day,
		@Nullable @Pattern(regexp = HH_MM, message = "must be a time as HH:mm") String open,
		@Nullable @Pattern(regexp = HH_MM, message = "must be a time as HH:mm") String close) {

	static final String HH_MM = "^([01]\\d|2[0-3]):[0-5]\\d$";

	static DayHoursDto open(OpeningHours hours) {
		return new DayHoursDto(hours.day(), hours.open().toString(), hours.close().toString());
	}

	static DayHoursDto closed(DayOfWeek day) {
		return new DayHoursDto(day, null, null);
	}

	boolean isClosed() {
		return open == null && close == null;
	}

	/** The domain value, or empty for a closed day. Call only after {@link SettingsInputCheck} passed. */
	Optional<OpeningHours> toOpeningHours() {
		if (isClosed()) {
			return Optional.empty();
		}
		return Optional.of(new OpeningHours(day, LocalTime.parse(open), LocalTime.parse(close)));
	}

}
