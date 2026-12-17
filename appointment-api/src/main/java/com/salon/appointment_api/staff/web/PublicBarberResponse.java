package com.salon.appointment_api.staff.web;

import java.util.UUID;

/** One entry of GET /api/public/barbers. */
public record PublicBarberResponse(UUID id, String name) {
}
