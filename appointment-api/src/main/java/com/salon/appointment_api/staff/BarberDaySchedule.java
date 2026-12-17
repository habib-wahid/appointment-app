package com.salon.appointment_api.staff;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * One barber's schedule for one date, in the shape {@code scheduling.BarberDay} needs (BR2).
 * Occupied intervals (existing appointments) come from {@code booking}.
 *
 * @param barberId     the barber
 * @param date         the date in the salon's zone
 * @param active       false when the owner has deactivated the barber: not working (BR2), even
 *                     if hours are set
 * @param workingHours that weekday's working windows, sorted by start (empty when not worked)
 * @param weeklyOffDay the date falls on the barber's weekly off day
 * @param onLeave      the date is inside one of the barber's leave ranges
 * @param timeBlocks   the barber's time blocks on that date (A7), sorted by start; they never
 *                     overlap each other. Not clipped to the working hours.
 */
public record BarberDaySchedule(UUID barberId, LocalDate date, boolean active, List<WorkingWindow> workingHours,
		boolean weeklyOffDay, boolean onLeave, List<BlockedWindow> timeBlocks) {

	public BarberDaySchedule {
		Objects.requireNonNull(barberId, "barberId");
		Objects.requireNonNull(date, "date");
		workingHours = List.copyOf(Objects.requireNonNull(workingHours, "workingHours"));
		timeBlocks = List.copyOf(Objects.requireNonNull(timeBlocks, "timeBlocks"));
	}

	/** Whether the barber works at all that date (active, not off, not on leave, has hours). */
	public boolean isWorking() {
		return active && !weeklyOffDay && !onLeave && !workingHours.isEmpty();
	}

}
