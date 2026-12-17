package com.salon.appointment_api.salon.internal;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import com.salon.appointment_api.salon.OpeningHours;
import com.salon.appointment_api.salon.SalonRules;
import com.salon.appointment_api.salon.SalonSettings;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * The salon aggregate (A3). Its id is the {@code salonId} every other aggregate carries.
 * Created only by the seed migration in phase 1.
 */
@Entity
@Table(name = "salon")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class Salon {

	@Id
	private UUID id;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false)
	private String phone;

	@Column(name = "zone_id", nullable = false)
	private String zoneId;

	@Embedded
	private RuleSettings rules;

	@ElementCollection
	@CollectionTable(name = "salon_opening_hours", joinColumns = @JoinColumn(name = "salon_id"))
	private Set<OpeningHoursEntry> openingHours = new HashSet<>();

	@ElementCollection
	@CollectionTable(name = "salon_holiday", joinColumns = @JoinColumn(name = "salon_id"))
	@Column(name = "holiday", nullable = false)
	private Set<LocalDate> holidays = new HashSet<>();

	/** Replaces opening hours, holidays and rule values (PUT semantics). */
	void changeSettings(Collection<OpeningHours> newOpeningHours, Collection<LocalDate> newHolidays,
			SalonRules newRules) {
		long distinctDays = newOpeningHours.stream().map(OpeningHours::day).distinct().count();
		if (distinctDays != newOpeningHours.size()) {
			throw new IllegalArgumentException("Each weekday may have at most one opening-hours entry");
		}
		openingHours.clear();
		newOpeningHours
			.forEach(hours -> openingHours.add(new OpeningHoursEntry(hours.day(), hours.open(), hours.close())));
		holidays.clear();
		holidays.addAll(newHolidays);
		rules = RuleSettings.from(newRules);
	}

	SalonSettings toSettings() {
		List<OpeningHours> hours = openingHours.stream()
			.map(entry -> new OpeningHours(entry.getDay(), entry.getOpensAt(), entry.getClosesAt()))
			.toList();
		return new SalonSettings(id, name, phone, ZoneId.of(zoneId), hours, new TreeSet<>(holidays),
				rules.toRules());
	}

}
