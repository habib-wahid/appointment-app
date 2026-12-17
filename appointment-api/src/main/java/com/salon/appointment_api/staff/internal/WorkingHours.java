package com.salon.appointment_api.staff.internal;

import java.time.DayOfWeek;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import org.hibernate.annotations.JdbcType;
import org.hibernate.type.descriptor.jdbc.LocalTimeJdbcType;

/**
 * One working window on a weekday, half-open {@code [start, end)} in the salon's zone.
 *
 * <p>{@code LocalTimeJdbcType} binds the value as-is: wall-clock times have no zone, and the global
 * {@code hibernate.jdbc.time_zone: UTC} would otherwise shift them by the JVM's offset.
 */
@Embeddable
public record WorkingHours(
		@Enumerated(EnumType.STRING) @Column(name = "day_of_week", nullable = false) DayOfWeek day,
		@Column(name = "start_time", nullable = false) @JdbcType(LocalTimeJdbcType.class) LocalTime start,
		@Column(name = "end_time", nullable = false) @JdbcType(LocalTimeJdbcType.class) LocalTime end) {

	boolean overlaps(WorkingHours other) {
		return day == other.day && start.isBefore(other.end) && other.start.isBefore(end);
	}

}
