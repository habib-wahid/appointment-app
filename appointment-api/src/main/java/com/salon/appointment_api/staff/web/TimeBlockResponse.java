package com.salon.appointment_api.staff.web;

import java.time.Instant;
import java.util.UUID;

import com.salon.appointment_api.staff.internal.TimeBlockDetails;
import org.jspecify.annotations.Nullable;

/** POST /api/admin/blocks and each entry of GET /api/admin/blocks. */
public record TimeBlockResponse(UUID id, UUID barberId, Instant start, Instant end, @Nullable String reason) {

	static TimeBlockResponse of(TimeBlockDetails d) {
		return new TimeBlockResponse(d.id(), d.barberId(), d.start(), d.end(), d.reason());
	}

}
