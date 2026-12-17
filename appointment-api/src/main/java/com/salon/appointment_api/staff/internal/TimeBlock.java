package com.salon.appointment_api.staff.internal;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcType;
import org.hibernate.type.descriptor.jdbc.LocalDateJdbcType;
import org.hibernate.type.descriptor.jdbc.LocalTimeJdbcType;
import org.jspecify.annotations.Nullable;

/**
 * Aggregate root: a time block of one barber (A7), half-open {@code [start, end)} wall-clock
 * time on one date in the salon's zone. The barber takes no bookings then (BR2).
 *
 * <p>{@code LocalDateJdbcType} / {@code LocalTimeJdbcType} bind the values as-is: the global
 * {@code hibernate.jdbc.time_zone: UTC} would otherwise shift them by the JVM's offset.
 */
@Entity
@Table(name = "barber_time_block")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TimeBlock {

	@Id
	private UUID id;

	@Column(name = "salon_id", nullable = false, updatable = false)
	private UUID salonId;

	@Column(name = "barber_id", nullable = false, updatable = false)
	private UUID barberId;

	@Column(name = "block_date", nullable = false, updatable = false)
	@JdbcType(LocalDateJdbcType.class)
	private LocalDate date;

	@Column(name = "start_time", nullable = false, updatable = false)
	@JdbcType(LocalTimeJdbcType.class)
	private LocalTime start;

	@Column(name = "end_time", nullable = false, updatable = false)
	@JdbcType(LocalTimeJdbcType.class)
	private LocalTime end;

	@Column(length = 100, updatable = false)
	private @Nullable String reason;

	static TimeBlock create(UUID salonId, UUID barberId, LocalDate date, LocalTime start, LocalTime end,
			@Nullable String reason) {
		if (!end.isAfter(start)) {
			throw new IllegalArgumentException("Time block must end after it starts");
		}
		TimeBlock block = new TimeBlock();
		block.id = UUID.randomUUID();
		block.salonId = Objects.requireNonNull(salonId, "salonId");
		block.barberId = Objects.requireNonNull(barberId, "barberId");
		block.date = Objects.requireNonNull(date, "date");
		block.start = start;
		block.end = end;
		block.reason = reason;
		return block;
	}

	/** Whether this block overlaps {@code [from, to)} on its date; touching is not overlapping. */
	boolean overlaps(LocalTime from, LocalTime to) {
		return start.isBefore(to) && from.isBefore(end);
	}

}
