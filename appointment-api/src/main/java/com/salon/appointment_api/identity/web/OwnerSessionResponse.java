package com.salon.appointment_api.identity.web;

/** The logged-in owner, returned by {@code POST} and {@code GET /api/admin/session}. */
public record OwnerSessionResponse(String phone) {
}
