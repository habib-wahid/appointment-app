package com.salon.appointment_api.staff.internal;

import java.time.DayOfWeek;
import java.util.List;

import org.jspecify.annotations.Nullable;

/** The owner's edit of a barber (PUT /api/admin/barbers/{id}). Lists keep request order for error paths. */
public record BarberChange(String name, boolean active, int displayOrder, @Nullable DayOfWeek offDay,
		List<WorkingHours> weeklyHours, List<Leave> leave) {

	public BarberChange {
		weeklyHours = List.copyOf(weeklyHours);
		leave = List.copyOf(leave);
	}

}
