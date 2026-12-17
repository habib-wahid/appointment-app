package com.salon.appointment_api.staff;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.salon.appointment_api.staff.internal.Barber;
import com.salon.appointment_api.staff.internal.BarberRepository;
import com.salon.appointment_api.staff.internal.TimeBlockRepository;
import com.salon.appointment_api.staff.internal.WorkingHours;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read API of the staff module for other modules (scheduling, and booking from 2.6).
 */
@Service
@Transactional(readOnly = true)
public class Barbers {

	private final BarberRepository repository;

	private final TimeBlockRepository timeBlocks;

	Barbers(BarberRepository repository, TimeBlockRepository timeBlocks) {
		this.repository = repository;
		this.timeBlocks = timeBlocks;
	}

	/**
	 * The salon's active barbers in list order: display order, then id. This is the order the
	 * public barber list shows and the order "any available" tries barbers in (BR8).
	 */
	public List<BarberSummary> activeInOrder(UUID salonId) {
		return repository.findBySalonIdAndActiveTrueOrderByDisplayOrderAscIdAsc(salonId).stream()
			.map(b -> new BarberSummary(b.getId(), b.getName(), b.getDisplayOrder()))
			.toList();
	}

	/**
	 * One barber's schedule on a date: that weekday's working hours, whether the date is the
	 * weekly off day or a leave day, and the time blocks on that date (BR2, A7). Empty if the salon has no such barber. An inactive
	 * barber is returned with {@code active = false}; treat that as not working.
	 */
	public Optional<BarberDaySchedule> schedule(UUID salonId, UUID barberId, LocalDate date) {
		return repository.findByIdAndSalonId(barberId, salonId).map(barber -> scheduleOf(barber, date));
	}

	private BarberDaySchedule scheduleOf(Barber barber, LocalDate date) {
		List<WorkingWindow> hours = barber.getWeeklyHours().stream()
			.filter(h -> h.day() == date.getDayOfWeek())
			.sorted(Comparator.comparing(WorkingHours::start))
			.map(h -> new WorkingWindow(h.start(), h.end()))
			.toList();
		boolean onLeave = barber.getLeave().stream().anyMatch(l -> l.includes(date));
		List<BlockedWindow> blocks = timeBlocks.findByBarberIdAndDateOrderByStartAsc(barber.getId(), date).stream()
			.map(b -> new BlockedWindow(b.getStart(), b.getEnd()))
			.toList();
		return new BarberDaySchedule(barber.getId(), date, barber.isActive(), hours,
				date.getDayOfWeek() == barber.getWeeklyOffDay(), onLeave, blocks);
	}

}
