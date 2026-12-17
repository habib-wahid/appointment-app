package com.salon.appointment_api.staff.web;

import java.time.DayOfWeek;
import java.util.List;

import com.salon.appointment_api.staff.internal.BarberChange;
import com.salon.appointment_api.staff.internal.Leave;
import com.salon.appointment_api.staff.internal.WorkingHours;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** Body of PUT /api/admin/barbers/{id}: the whole editable barber, replaced as one. */
public record BarberScheduleRequest(
		@NotBlank @Size(max = 100) String name,
		@NotNull Boolean active,
		@NotNull @Min(0) Integer displayOrder,
		@Nullable DayOfWeek offDay,
		@NotNull @Size(max = 50) List<@NotNull @Valid WorkingHoursDto> weeklyHours,
		@NotNull @Size(max = 100) List<@NotNull @Valid LeaveDto> leave) {

	BarberChange toChange() {
		return new BarberChange(name, active, displayOrder, offDay,
				weeklyHours.stream().map(h -> new WorkingHours(h.day(), h.start(), h.end())).toList(),
				leave.stream().map(l -> new Leave(l.start(), l.end())).toList());
	}

}
