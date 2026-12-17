package com.salon.appointment_api.scheduling.web;

import java.time.Instant;

import com.salon.appointment_api.FixedClockConfiguration;
import com.salon.appointment_api.FixedClockConfiguration.MutableClock;
import com.salon.appointment_api.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Public availability endpoints (C2, C3, backlog 2.6) against the seeded salon, barbers and
 * services. "Now" is Saturday 2026-12-19 09:00 Dhaka (03:00Z); the window is 7 days (BR5), so the
 * bookable dates are 19–26 Dec. The salon is open 10:00–21:00 except Friday (25 Dec). Rahim works
 * 10–20, Karim 10–21, Sajib 10–18 (Wednesday 14–21); all are off on Friday. Haircut is 30 min and
 * the buffer 5 min (BR4), so a start needs 35 min. Dhaka is UTC+6: 10:00 local is 04:00Z.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FixedClockConfiguration.class })
@Transactional
class PublicAvailabilityControllerTests {

	static final String HAIRCUT = "00000000-0000-0000-0001-000000000001";

	static final String RAHIM = "00000000-0000-0000-0000-0000000000b1";

	static final String KARIM = "00000000-0000-0000-0000-0000000000b2";

	static final String SAJIB = "00000000-0000-0000-0000-0000000000b3";

	static final String SALON = "00000000-0000-0000-0000-000000000001";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	MutableClock clock;

	@Autowired
	EntityManager entityManager;

	@BeforeEach
	void resetClock() {
		clock.set(FixedClockConfiguration.DEFAULT_NOW);
	}

	// ------------------------------------------------------------------ free start times

	@Test
	void listsTheBarbersFreeStartTimesOnTheSlotGrid_C3_BR3() throws Exception {
		// Monday: Karim 10:00–21:00. Last start 20:00 (20:00 + 30 + 5 = 20:35 ≤ 21:00; 20:30 would end 21:05).
		slots(KARIM, "2026-12-21")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.date").value("2026-12-21"))
			.andExpect(jsonPath("$.slots", hasSize(21)))
			.andExpect(jsonPath("$.slots[0].start").value("2026-12-21T04:00:00Z"))
			.andExpect(jsonPath("$.slots[1].start").value("2026-12-21T04:30:00Z"))
			.andExpect(jsonPath("$.slots[20].start").value("2026-12-21T14:00:00Z"));
	}

	@Test
	void slotIntervalComesFromTheSettings_BR3() throws Exception {
		jdbc.update("UPDATE salon SET slot_interval_min = 15 WHERE id = ?::uuid", SALON);

		slots(KARIM, "2026-12-21")
			.andExpect(jsonPath("$.slots[1].start").value("2026-12-21T04:15:00Z"));
	}

	@Test
	void lastStartRespectsTheSalonsClosingEvenWhenTheBarberWorksLonger_BR2() throws Exception {
		jdbc.update("UPDATE salon_opening_hours SET closes_at = '19:00' WHERE day_of_week = 'MONDAY'");

		// Karim works to 21:00 but the salon closes at 19:00: last start 18:00 (ends 18:35).
		slots(KARIM, "2026-12-21")
			.andExpect(jsonPath("$.slots[-1:].start", contains("2026-12-21T12:00:00Z")));
	}

	@Test
	void noSlotsOnASalonHoliday_BR2() throws Exception {
		jdbc.update("INSERT INTO salon_holiday (salon_id, holiday) VALUES (?::uuid, '2026-12-22')", SALON);

		slots(KARIM, "2026-12-22").andExpect(jsonPath("$.slots", hasSize(0)));
		days(KARIM).andExpect(jsonPath("$.days[3].date").value("2026-12-22"))
			.andExpect(jsonPath("$.days[3].state").value("CLOSED"));
	}

	@Test
	void noSlotsOnAClosedWeekday_BR2() throws Exception {
		slots(null, "2026-12-25").andExpect(jsonPath("$.slots", hasSize(0)));
	}

	@Test
	void noSlotsOnTheBarbersWeeklyOffDay_BR2() throws Exception {
		jdbc.update("DELETE FROM barber_working_hours WHERE barber_id = ?::uuid AND day_of_week = 'MONDAY'", SAJIB);
		jdbc.update("UPDATE barber SET weekly_off_day = 'MONDAY' WHERE id = ?::uuid", SAJIB);

		slots(SAJIB, "2026-12-21").andExpect(jsonPath("$.slots", hasSize(0)));
		days(SAJIB).andExpect(jsonPath("$.days[2].date").value("2026-12-21"))
			.andExpect(jsonPath("$.days[2].state").value("OFF"));
	}

	@Test
	void noSlotsWhileTheBarberIsOnLeave_BR2() throws Exception {
		jdbc.update("INSERT INTO barber_leave (barber_id, start_date, end_date) VALUES (?::uuid, '2026-12-23', '2026-12-23')",
				SAJIB);

		slots(SAJIB, "2026-12-23").andExpect(jsonPath("$.slots", hasSize(0)));
		days(SAJIB).andExpect(jsonPath("$.days[4].date").value("2026-12-23"))
			.andExpect(jsonPath("$.days[4].state").value("OFF"));
	}

	@Test
	void noStartWhoseServiceAndBufferOverlapATimeBlock_BR2_BR4() throws Exception {
		// Karim blocked 13:00–14:00 local on Monday.
		jdbc.update("INSERT INTO barber_time_block (id, salon_id, barber_id, block_date, start_time, end_time)"
				+ " VALUES (gen_random_uuid(), ?::uuid, ?::uuid, '2026-12-21', '13:00', '14:00')", SALON, KARIM);

		slots(KARIM, "2026-12-21")
			.andExpect(jsonPath("$.slots[*].start", hasItem("2026-12-21T06:00:00Z"))) // 12:00, ends 12:35
			.andExpect(jsonPath("$.slots[*].start", not(hasItem("2026-12-21T06:30:00Z")))) // 12:30 ends 13:05
			.andExpect(jsonPath("$.slots[*].start", not(hasItem("2026-12-21T07:00:00Z"))))
			.andExpect(jsonPath("$.slots[*].start", not(hasItem("2026-12-21T07:30:00Z"))))
			.andExpect(jsonPath("$.slots[*].start", hasItem("2026-12-21T08:00:00Z"))); // 14:00
	}

	@Test
	void noSlotsBeyondTheBookingWindow_BR5() throws Exception {
		slots(KARIM, "2026-12-26").andExpect(jsonPath("$.slots", not(hasSize(0))));
		slots(KARIM, "2026-12-27").andExpect(jsonPath("$.slots", hasSize(0)));
	}

	@Test
	void noSlotsOnAPastDate_BR5() throws Exception {
		slots(KARIM, "2026-12-17").andExpect(jsonPath("$.slots", hasSize(0)));
	}

	@Test
	void todayStartsOnlyAfterTheMinimumNotice_BR6() throws Exception {
		clock.set(Instant.parse("2026-12-19T05:10:00Z")); // 11:10 local; notice 30 min → from 11:40

		slots(KARIM, "2026-12-19")
			.andExpect(jsonPath("$.slots[0].start").value("2026-12-19T06:00:00Z")); // 12:00
	}

	@Test
	void anyAvailableListsStartsFreeForAtLeastOneBarber_C2_BR8() throws Exception {
		// Wednesday: Rahim and Karim on leave, so only Sajib (14:00–21:00) is left.
		jdbc.update("INSERT INTO barber_leave (barber_id, start_date, end_date) VALUES (?::uuid, '2026-12-23', '2026-12-23')",
				RAHIM);
		jdbc.update("INSERT INTO barber_leave (barber_id, start_date, end_date) VALUES (?::uuid, '2026-12-23', '2026-12-23')",
				KARIM);

		slots(null, "2026-12-23")
			.andExpect(jsonPath("$.slots", hasSize(13)))
			.andExpect(jsonPath("$.slots[0].start").value("2026-12-23T08:00:00Z")) // 14:00
			.andExpect(jsonPath("$.slots[12].start").value("2026-12-23T14:00:00Z")); // 20:00
	}

	@Test
	void anyAvailableCombinesAllActiveBarbers_C2() throws Exception {
		// Wednesday: Rahim 10–20, Karim 10–21, Sajib 14–21 → 10:00 … 20:00.
		slots(null, "2026-12-23")
			.andExpect(jsonPath("$.slots", hasSize(21)))
			.andExpect(jsonPath("$.slots[0].start").value("2026-12-23T04:00:00Z"));
	}

	// ------------------------------------------------------------------ days

	@Test
	void daysCoverTodayToTheEndOfTheBookingWindow_BR5() throws Exception {
		days(null)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.days", hasSize(8)))
			.andExpect(jsonPath("$.days[0].date").value("2026-12-19"))
			.andExpect(jsonPath("$.days[7].date").value("2026-12-26"))
			.andExpect(jsonPath("$.days[*].state", contains("OPEN", "OPEN", "OPEN", "OPEN", "OPEN", "OPEN",
					"CLOSED", "OPEN")));
	}

	@Test
	void anyAvailableDayIsOffOnlyWhenNoBarberWorks_C2() throws Exception {
		for (String barber : new String[] { RAHIM, KARIM }) {
			jdbc.update("INSERT INTO barber_leave (barber_id, start_date, end_date) VALUES (?::uuid, '2026-12-23', '2026-12-23')",
					barber);
		}
		days(null).andExpect(jsonPath("$.days[4].state").value("OPEN"));

		jdbc.update("INSERT INTO barber_leave (barber_id, start_date, end_date) VALUES (?::uuid, '2026-12-23', '2026-12-23')",
				SAJIB);
		entityManager.clear(); // the barbers loaded by the first call are cached in this test's transaction
		days(null).andExpect(jsonPath("$.days[4].state").value("OFF"));
	}

	@Test
	void windowLengthComesFromTheSettings_BR5() throws Exception {
		jdbc.update("UPDATE salon SET booking_window_days = 2 WHERE id = ?::uuid", SALON);

		days(KARIM).andExpect(jsonPath("$.days", hasSize(3)));
	}

	// ------------------------------------------------------------------ errors

	@Test
	void unknownServiceIsNotFound() throws Exception {
		mvc.perform(get("/api/public/availability").param("serviceId", "00000000-0000-0000-0001-0000000000ff")
				.param("date", "2026-12-21"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void inactiveServiceIsNotFound_A1() throws Exception {
		jdbc.update("UPDATE service SET active = false WHERE id = ?::uuid", HAIRCUT);

		slots(KARIM, "2026-12-21").andExpect(status().isNotFound());
		days(KARIM).andExpect(status().isNotFound());
	}

	@Test
	void inactiveBarberIsNotFound() throws Exception {
		jdbc.update("UPDATE barber SET active = false WHERE id = ?::uuid", KARIM);

		slots(KARIM, "2026-12-21").andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
		days(KARIM).andExpect(status().isNotFound());
	}

	@Test
	void inactiveBarberIsLeftOutOfAnyAvailable_C2() throws Exception {
		jdbc.update("UPDATE barber SET active = false WHERE id IN (?::uuid, ?::uuid)", RAHIM, KARIM);

		// Monday: only Sajib (10–18) is left; last start 17:00.
		slots(null, "2026-12-21")
			.andExpect(jsonPath("$.slots", hasSize(15)))
			.andExpect(jsonPath("$.slots[*].start", everyItem(not("2026-12-21T11:30:00Z"))));
	}

	@Test
	void missingDateIsABadRequest() throws Exception {
		mvc.perform(get("/api/public/availability").param("serviceId", HAIRCUT))
			.andExpect(status().isBadRequest());
	}

	@Test
	void malformedDateIsABadRequest() throws Exception {
		mvc.perform(get("/api/public/availability").param("serviceId", HAIRCUT).param("date", "21-12-2026"))
			.andExpect(status().isBadRequest());
	}

	private ResultActions slots(String barberId, String date) throws Exception {
		var request = get("/api/public/availability").param("serviceId", HAIRCUT).param("date", date);
		if (barberId != null) {
			request.param("barberId", barberId);
		}
		return mvc.perform(request);
	}

	private ResultActions days(String barberId) throws Exception {
		var request = get("/api/public/availability/days").param("serviceId", HAIRCUT);
		if (barberId != null) {
			request.param("barberId", barberId);
		}
		return mvc.perform(request);
	}

}
