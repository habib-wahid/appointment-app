package com.salon.appointment_api.staff;

import java.util.UUID;

/**
 * An active barber as other modules and the public barber list see it.
 *
 * @param id           the barber's id
 * @param name         the name shown to customers
 * @param displayOrder position in the barber list; lower comes first (ties broken by id)
 */
public record BarberSummary(UUID id, String name, int displayOrder) {
}
