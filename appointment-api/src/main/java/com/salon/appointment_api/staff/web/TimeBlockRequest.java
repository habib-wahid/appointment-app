package com.salon.appointment_api.staff.web;

import java.time.Instant;
import java.util.UUID;

import com.salon.appointment_api.staff.internal.NewTimeBlock;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * Body of POST /api/admin/blocks (A7): {@code start} and {@code end} are instants on one date in
 * the salon's zone, half-open; {@code reason} is optional.
 */
public record TimeBlockRequest(
		@NotNull UUID barberId,
		@NotNull Instant start,
		@NotNull Instant end,
		@Nullable @Size(max = 100) String reason) {

	NewTimeBlock toNewTimeBlock() {
		return new NewTimeBlock(barberId, start, end, reason);
	}

}
