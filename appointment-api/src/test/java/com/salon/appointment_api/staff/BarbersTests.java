package com.salon.appointment_api.staff;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import com.salon.appointment_api.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The staff module's public API, which the scheduling adapter will use to build a
 * {@code BarberDay} (BR2) and the "any available" candidate order (BR8).
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class BarbersTests {

	static final UUID SALON = UUID.fromString("00000000-0000-0000-0000-000000000001");

	static final UUID SAJIB = UUID.fromString("00000000-0000-0000-0000-0000000000b3");

	@Autowired
	Barbers barbers;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void activeInOrderListsActiveBarbersByDisplayOrderThenId_BR8() {
		UUID low = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
		UUID high = UUID.fromString("00000000-0000-0000-0000-0000000000a2");
		jdbc.update("INSERT INTO barber (id, salon_id, name, active, display_order) VALUES (?, ?, 'Tie B', true, 0)",
				high, SALON);
		jdbc.update("INSERT INTO barber (id, salon_id, name, active, display_order) VALUES (?, ?, 'Tie A', true, 0)",
				low, SALON);
		jdbc.update("INSERT INTO barber (id, salon_id, name, active, display_order) VALUES (?, ?, 'Off', false, 0)",
				UUID.randomUUID(), SALON);

		assertThat(barbers.activeInOrder(SALON)).extracting(BarberSummary::name)
			.containsExactly("Tie A", "Tie B", "Rahim", "Karim", "Sajib");
	}

	@Test
	void scheduleOnAWorkingDayHasThatWeekdaysHours_BR2() {
		// 2026-12-23 is a Wednesday: Sajib works 14:00–21:00.
		BarberDaySchedule day = barbers.schedule(SALON, SAJIB, LocalDate.parse("2026-12-23")).orElseThrow();

		assertThat(day.barberId()).isEqualTo(SAJIB);
		assertThat(day.workingHours()).containsExactly(new WorkingWindow(LocalTime.of(14, 0), LocalTime.of(21, 0)));
		assertThat(day.weeklyOffDay()).isFalse();
		assertThat(day.onLeave()).isFalse();
		assertThat(day.active()).isTrue();
		assertThat(day.isWorking()).isTrue();
	}

	@Test
	void inactiveBarberIsNotWorkingEvenWithHours_BR2() {
		jdbc.update("UPDATE barber SET active = false WHERE id = ?", SAJIB);

		BarberDaySchedule day = barbers.schedule(SALON, SAJIB, LocalDate.parse("2026-12-23")).orElseThrow();

		assertThat(day.active()).isFalse();
		assertThat(day.workingHours()).isNotEmpty();
		assertThat(day.isWorking()).isFalse();
	}

	@Test
	void scheduleOfAnotherSalonsBarberIsEmpty() {
		assertThat(barbers.schedule(UUID.randomUUID(), SAJIB, LocalDate.parse("2026-12-23"))).isEmpty();
	}

	@Test
	void scheduleOnTheWeeklyOffDayIsFlagged_BR2() {
		// 2026-12-25 is a Friday.
		BarberDaySchedule day = barbers.schedule(SALON, SAJIB, LocalDate.parse("2026-12-25")).orElseThrow();

		assertThat(day.weeklyOffDay()).isTrue();
		assertThat(day.workingHours()).isEmpty();
	}

	@Test
	void scheduleOnALeaveDayIsFlaggedIncludingBothEnds_BR2() {
		jdbc.update("INSERT INTO barber_leave (barber_id, start_date, end_date) VALUES (?, ?, ?)", SAJIB,
				LocalDate.parse("2026-12-20"), LocalDate.parse("2026-12-22"));

		assertThat(barbers.schedule(SALON, SAJIB, LocalDate.parse("2026-12-19")).orElseThrow().onLeave()).isFalse();
		assertThat(barbers.schedule(SALON, SAJIB, LocalDate.parse("2026-12-20")).orElseThrow().onLeave()).isTrue();
		assertThat(barbers.schedule(SALON, SAJIB, LocalDate.parse("2026-12-22")).orElseThrow().onLeave()).isTrue();
		assertThat(barbers.schedule(SALON, SAJIB, LocalDate.parse("2026-12-23")).orElseThrow().onLeave()).isFalse();
	}

	@Test
	void scheduleListsThatDatesTimeBlocksAsStoredWallClockTimes_A7_BR2() {
		String insert = "INSERT INTO barber_time_block (id, salon_id, barber_id, block_date, start_time, end_time, reason)"
				+ " VALUES (?, ?, ?, ?::date, ?::time, ?::time, 'Lunch')";
		jdbc.update(insert, UUID.randomUUID(), SALON, SAJIB, "2026-12-23", "17:00", "17:30");
		jdbc.update(insert, UUID.randomUUID(), SALON, SAJIB, "2026-12-23", "15:00", "15:45");
		jdbc.update(insert, UUID.randomUUID(), SALON, SAJIB, "2026-12-24", "12:00", "12:45");

		assertThat(barbers.schedule(SALON, SAJIB, LocalDate.parse("2026-12-23")).orElseThrow().timeBlocks())
			.containsExactly(new BlockedWindow(LocalTime.of(15, 0), LocalTime.of(15, 45)),
					new BlockedWindow(LocalTime.of(17, 0), LocalTime.of(17, 30)));
	}

	@Test
	void scheduleWithoutBlocksHasNoTimeBlocks_A7() {
		assertThat(barbers.schedule(SALON, SAJIB, LocalDate.parse("2026-12-23")).orElseThrow().timeBlocks()).isEmpty();
	}

	@Test
	void scheduleOfUnknownBarberIsEmpty() {
		assertThat(barbers.schedule(SALON, UUID.randomUUID(), LocalDate.parse("2026-12-23"))).isEmpty();
	}

	@Test
	void databaseRejectsOverlappingLeaveForOneBarber() {
		jdbc.update("INSERT INTO barber_leave (barber_id, start_date, end_date) VALUES (?, ?, ?)", SAJIB,
				LocalDate.parse("2026-12-20"), LocalDate.parse("2026-12-22"));

		org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
				"INSERT INTO barber_leave (barber_id, start_date, end_date) VALUES (?, ?, ?)", SAJIB,
				LocalDate.parse("2026-12-22"), LocalDate.parse("2026-12-24")))
			.isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
	}

}
