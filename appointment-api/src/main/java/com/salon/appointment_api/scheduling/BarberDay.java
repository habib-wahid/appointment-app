package com.salon.appointment_api.scheduling;

import java.util.List;
import java.util.Objects;

/**
 * One barber's schedule and existing appointments for one date.
 *
 * @param workingHours      the barber's weekly working hours for that weekday (one or more windows)
 * @param weeklyOffDay      the date is the barber's weekly off day
 * @param onLeave           the barber is on leave that date
 * @param timeBlocks        ad-hoc unavailable ranges (lunch, errand) on that date
 * @param occupiedIntervals occupied intervals of the barber's existing appointments whose status is
 *                          BOOKED, ARRIVED or COMPLETED (not CANCELLED or NO_SHOW), each already
 *                          including the buffer (BR4). See {@link OccupiedIntervals}.
 */
public record BarberDay(
		List<TimeRange> workingHours,
		boolean weeklyOffDay,
		boolean onLeave,
		List<TimeRange> timeBlocks,
		List<OccupiedInterval> occupiedIntervals) {

	public BarberDay {
		workingHours = List.copyOf(Objects.requireNonNull(workingHours, "workingHours"));
		timeBlocks = List.copyOf(Objects.requireNonNull(timeBlocks, "timeBlocks"));
		occupiedIntervals = List.copyOf(Objects.requireNonNull(occupiedIntervals, "occupiedIntervals"));
	}

	boolean isWorking() {
		return !weeklyOffDay && !onLeave && !workingHours.isEmpty();
	}

}
