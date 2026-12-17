package com.salon.appointment_api.staff.internal;

import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

/** A barber with the full weekly schedule and leave, as the owner sees it. Lists are sorted. */
public record BarberDetails(UUID id, String name, boolean active, int displayOrder, @Nullable DayOfWeek offDay,
		List<WorkingHours> weeklyHours, List<Leave> leave) {

	static BarberDetails of(Barber b) {
		return new BarberDetails(b.getId(), b.getName(), b.isActive(), b.getDisplayOrder(), b.getWeeklyOffDay(),
				b.getWeeklyHours().stream()
					.sorted(Comparator.comparing(WorkingHours::day).thenComparing(WorkingHours::start))
					.toList(),
				b.getLeave().stream().sorted(Comparator.comparing(Leave::start)).toList());
	}

}
