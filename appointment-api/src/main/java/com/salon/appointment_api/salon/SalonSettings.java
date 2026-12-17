package com.salon.appointment_api.salon;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Snapshot of one salon: profile, zone, opening hours, holidays and rule values (A3).
 *
 * @param salonId      the salon's id
 * @param name         shown to customers and in SMS
 * @param phone        the salon's contact number
 * @param zone         the salon's time zone; slot math and display use it
 * @param openingHours open weekdays only, Saturday first (the Bangladesh week); a missing weekday is closed
 * @param holidays     dates the whole salon is closed, ascending
 * @param rules        the owner-configurable rule values (BR3–BR7, BR10, BR11)
 */
public record SalonSettings(UUID salonId, String name, String phone, ZoneId zone, List<OpeningHours> openingHours,
		SortedSet<LocalDate> holidays, SalonRules rules) {

	/** Saturday first, the order the salon's week is shown in. */
	public static final Comparator<DayOfWeek> WEEK_ORDER = Comparator
		.comparingInt(day -> (day.getValue() + 1) % 7);

	public SalonSettings {
		Objects.requireNonNull(salonId, "salonId");
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(phone, "phone");
		Objects.requireNonNull(zone, "zone");
		Objects.requireNonNull(rules, "rules");
		openingHours = Objects.requireNonNull(openingHours, "openingHours").stream()
			.sorted(Comparator.comparing(OpeningHours::day, WEEK_ORDER))
			.toList();
		holidays = Collections.unmodifiableSortedSet(new TreeSet<>(Objects.requireNonNull(holidays, "holidays")));
	}

	/** The opening hours on this weekday, or empty when the salon is closed that weekday. */
	public Optional<OpeningHours> hoursOn(DayOfWeek day) {
		return openingHours.stream().filter(hours -> hours.day() == day).findFirst();
	}

	/** Whether this date is a salon holiday. */
	public boolean isHoliday(LocalDate date) {
		return holidays.contains(date);
	}

}
