package com.salon.appointment_api.staff.internal;

import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

/** A time block as the owner sees it, with start and end as instants (UTC). */
public record TimeBlockDetails(UUID id, UUID barberId, Instant start, Instant end, @Nullable String reason) {

	static TimeBlockDetails of(TimeBlock b, ZoneId zone) {
		return new TimeBlockDetails(b.getId(), b.getBarberId(), b.getDate().atTime(b.getStart()).atZone(zone).toInstant(),
				b.getDate().atTime(b.getEnd()).atZone(zone).toInstant(), b.getReason());
	}

}
