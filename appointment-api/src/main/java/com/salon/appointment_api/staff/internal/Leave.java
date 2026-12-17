package com.salon.appointment_api.staff.internal;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.hibernate.annotations.JdbcType;
import org.hibernate.type.descriptor.jdbc.LocalDateJdbcType;

/**
 * Leave from {@code start} to {@code end}, both inclusive, as dates in the salon's zone.
 * {@code LocalDateJdbcType} binds the dates as-is, unaffected by {@code hibernate.jdbc.time_zone}.
 */
@Embeddable
public record Leave(
		@Column(name = "start_date", nullable = false) @JdbcType(LocalDateJdbcType.class) LocalDate start,
		@Column(name = "end_date", nullable = false) @JdbcType(LocalDateJdbcType.class) LocalDate end) {

	public boolean includes(LocalDate date) {
		return !date.isBefore(start) && !date.isAfter(end);
	}

	boolean overlaps(Leave other) {
		return !start.isAfter(other.end) && !other.start.isAfter(end);
	}

}
