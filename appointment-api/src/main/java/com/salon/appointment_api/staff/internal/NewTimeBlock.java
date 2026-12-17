package com.salon.appointment_api.staff.internal;

import java.time.Instant;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

/** The owner's new time block (POST /api/admin/blocks), as sent: instants, not yet validated. */
public record NewTimeBlock(UUID barberId, Instant start, Instant end, @Nullable String reason) {
}
