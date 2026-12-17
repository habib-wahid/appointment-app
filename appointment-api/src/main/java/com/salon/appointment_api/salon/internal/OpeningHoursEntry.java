package com.salon.appointment_api.salon.internal;

import java.time.DayOfWeek;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcType;
import org.hibernate.type.descriptor.jdbc.LocalTimeJdbcType;

/**
 * One row of {@code salon_opening_hours}: an open weekday. A class, not a record: Hibernate
 * instantiates record embeddables by component name order, which silently swaps same-typed columns.
 */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
class OpeningHoursEntry {

	@Enumerated(EnumType.STRING)
	@Column(name = "day_of_week", nullable = false, length = 9)
	private DayOfWeek day;

	// LocalTimeJdbcType binds the wall-clock time as is. The default TIME binding applies
	// hibernate.jdbc.time_zone (UTC) and would shift opening hours by the JVM's offset.
	@Column(name = "opens_at", nullable = false)
	@JdbcType(LocalTimeJdbcType.class)
	private LocalTime opensAt;

	@Column(name = "closes_at", nullable = false)
	@JdbcType(LocalTimeJdbcType.class)
	private LocalTime closesAt;

}
