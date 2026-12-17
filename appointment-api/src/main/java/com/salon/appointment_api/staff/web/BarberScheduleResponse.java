package com.salon.appointment_api.staff.web;

import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

import com.salon.appointment_api.staff.internal.BarberDetails;
import org.jspecify.annotations.Nullable;

/** GET/PUT /api/admin/barbers/{id} and each entry of GET /api/admin/barbers. */
public record BarberScheduleResponse(UUID id, String name, boolean active, int displayOrder,
		@Nullable DayOfWeek offDay, List<WorkingHoursDto> weeklyHours, List<LeaveDto> leave) {

	static BarberScheduleResponse of(BarberDetails d) {
		return new BarberScheduleResponse(d.id(), d.name(), d.active(), d.displayOrder(), d.offDay(),
				d.weeklyHours().stream().map(h -> new WorkingHoursDto(h.day(), h.start(), h.end())).toList(),
				d.leave().stream().map(l -> new LeaveDto(l.start(), l.end())).toList());
	}

}
