package com.salon.appointment_api.staff.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.salon.appointment_api.TestcontainersConfiguration;
import com.salon.appointment_api.staff.ConflictingBooking;
import com.salon.appointment_api.staff.UpcomingBookingsCheck;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Barber management (A2, backlog 2.2) against the real database. Each test runs in a
 * transaction that is rolled back, so the seeded barbers (Rahim, Karim, Sajib) stay intact.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, BarberControllerTests.StubBookings.class })
@Transactional
class BarberControllerTests {

	static final String SALON_ID = "00000000-0000-0000-0000-000000000001";

	static final String RAHIM = "00000000-0000-0000-0000-0000000000b1";

	static final String KARIM = "00000000-0000-0000-0000-0000000000b2";

	static final String SAJIB = "00000000-0000-0000-0000-0000000000b3";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	StubBookings bookings;

	@Autowired
	EntityManager entityManager;

	@AfterEach
	void clearStub() {
		bookings.clashes.clear();
		bookings.calls.clear();
	}

	// ------------------------------------------------------------------ public list

	@Test
	void publicListShowsSeededBarbersInDisplayOrder_A2() throws Exception {
		mvc.perform(get("/api/public/barbers"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].name").value(contains("Rahim", "Karim", "Sajib")))
			.andExpect(jsonPath("$[0].id").value(RAHIM))
			.andExpect(jsonPath("$[0].active").doesNotExist())
			.andExpect(jsonPath("$[0].weeklyHours").doesNotExist());
	}

	@Test
	void publicListHidesInactiveBarbersAndFollowsDisplayOrder_A2_BR8() throws Exception {
		insertBarber(UUID.randomUUID(), "Hidden", false, 0);
		insertBarber(UUID.randomUUID(), "First", true, 0);
		jdbc.update("UPDATE barber SET display_order = 9 WHERE id = ?::uuid", RAHIM);

		mvc.perform(get("/api/public/barbers"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].name").value(contains("First", "Karim", "Sajib", "Rahim")));
	}

	@Test
	void publicListDoesNotShowOtherSalonsBarbers() throws Exception {
		jdbc.update("INSERT INTO barber (id, salon_id, name, active, display_order) VALUES (?, ?, 'Elsewhere', true, 0)",
				UUID.randomUUID(), UUID.randomUUID());

		mvc.perform(get("/api/public/barbers"))
			.andExpect(jsonPath("$[*].name").value(not(hasItem("Elsewhere"))));
	}

	// ------------------------------------------------------------------ admin read

	@Test
	void adminListIncludesInactiveBarbersWithSchedules_A2() throws Exception {
		insertBarber(UUID.randomUUID(), "Retired", false, 4);

		mvc.perform(get("/api/admin/barbers").with(user("owner")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].name").value(contains("Rahim", "Karim", "Sajib", "Retired")))
			.andExpect(jsonPath("$[3].active").value(false))
			.andExpect(jsonPath("$[0].offDay").value("FRIDAY"))
			.andExpect(jsonPath("$[0].weeklyHours", hasSize(6)));
	}

	@Test
	void adminGetReturnsWeeklyHoursOffDayAndLeave_A2() throws Exception {
		mvc.perform(get("/api/admin/barbers/{id}", SAJIB).with(user("owner")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(SAJIB))
			.andExpect(jsonPath("$.name").value("Sajib"))
			.andExpect(jsonPath("$.active").value(true))
			.andExpect(jsonPath("$.displayOrder").value(3))
			.andExpect(jsonPath("$.offDay").value("FRIDAY"))
			.andExpect(jsonPath("$.weeklyHours", hasSize(6)))
			// Sorted Monday first, then by start.
			.andExpect(jsonPath("$.weeklyHours[2].day").value("WEDNESDAY"))
			.andExpect(jsonPath("$.weeklyHours[2].start").value("14:00"))
			.andExpect(jsonPath("$.weeklyHours[2].end").value("21:00"))
			.andExpect(jsonPath("$.leave", hasSize(0)));
	}

	@Test
	void adminGetOfUnknownBarberIs404() throws Exception {
		mvc.perform(get("/api/admin/barbers/{id}", UUID.randomUUID()).with(user("owner")))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void adminGetOfAnotherSalonsBarberIs404() throws Exception {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO barber (id, salon_id, name, active, display_order) VALUES (?, ?, 'Elsewhere', true, 0)",
				id, UUID.randomUUID());

		mvc.perform(get("/api/admin/barbers/{id}", id).with(user("owner")))
			.andExpect(status().isNotFound());
	}

	// ------------------------------------------------------------------ admin update

	@Test
	void updateReplacesHoursOffDayNameActiveAndOrder_A2() throws Exception {
		mvc.perform(update(KARIM, """
				{"name": "Karim Uddin", "active": false, "displayOrder": 7, "offDay": "TUESDAY",
				 "weeklyHours": [
				   {"day": "SATURDAY", "start": "10:00", "end": "14:00"},
				   {"day": "SATURDAY", "start": "15:00", "end": "21:00"},
				   {"day": "FRIDAY", "start": "16:00", "end": "21:00"}
				 ],
				 "leave": []}"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("Karim Uddin"))
			.andExpect(jsonPath("$.active").value(false))
			.andExpect(jsonPath("$.displayOrder").value(7))
			.andExpect(jsonPath("$.offDay").value("TUESDAY"))
			.andExpect(jsonPath("$.weeklyHours", hasSize(3)))
			.andExpect(jsonPath("$.weeklyHours[0].day").value("FRIDAY"))
			.andExpect(jsonPath("$.weeklyHours[1].start").value("10:00"))
			.andExpect(jsonPath("$.weeklyHours[2].start").value("15:00"));

		mvc.perform(get("/api/admin/barbers/{id}", KARIM).with(user("owner")))
			.andExpect(jsonPath("$.weeklyHours", hasSize(3)))
			.andExpect(jsonPath("$.offDay").value("TUESDAY"));
		mvc.perform(get("/api/public/barbers"))
			.andExpect(jsonPath("$[*].name").value(contains("Rahim", "Sajib")));
	}

	@Test
	void hoursAndLeaveAreStoredAsWallClockValuesWithoutZoneShift_A2() throws Exception {
		mvc.perform(update(KARIM, body(null, """
				[{"day": "MONDAY", "start": "10:00", "end": "18:30"}]""", """
				[{"start": "2026-12-20", "end": "2026-12-21"}]""")))
			.andExpect(status().isOk());

		org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
				"SELECT start_time::text || '-' || end_time::text FROM barber_working_hours WHERE barber_id = ?::uuid",
				String.class, KARIM))
			.isEqualTo("10:00:00-18:30:00");
		org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
				"SELECT start_date::text || '/' || end_date::text FROM barber_leave WHERE barber_id = ?::uuid",
				String.class, KARIM))
			.isEqualTo("2026-12-20/2026-12-21");

		entityManager.clear();
		mvc.perform(get("/api/admin/barbers/{id}", KARIM).with(user("owner")))
			.andExpect(jsonPath("$.weeklyHours[0].start").value("10:00"))
			.andExpect(jsonPath("$.weeklyHours[0].end").value("18:30"))
			.andExpect(jsonPath("$.leave[0].start").value("2026-12-20"));
	}

	@Test
	void offDayMayBeCleared_A2() throws Exception {
		mvc.perform(update(KARIM, body(null, "[]", "[]")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.offDay").doesNotExist());
	}

	@Test
	void addingAndRemovingLeave_A2() throws Exception {
		mvc.perform(update(SAJIB, body("\"FRIDAY\"", "[]", """
				[{"start": "2026-12-20", "end": "2026-12-20"}, {"start": "2026-12-28", "end": "2026-12-30"}]""")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.leave", hasSize(2)))
			.andExpect(jsonPath("$.leave[0].start").value("2026-12-20"))
			.andExpect(jsonPath("$.leave[0].end").value("2026-12-20"))
			.andExpect(jsonPath("$.leave[1].start").value("2026-12-28"))
			.andExpect(jsonPath("$.leave[1].end").value("2026-12-30"));

		mvc.perform(update(SAJIB, body("\"FRIDAY\"", "[]", """
				[{"start": "2026-12-28", "end": "2026-12-30"}]""")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.leave", hasSize(1)))
			.andExpect(jsonPath("$.leave[0].start").value("2026-12-28"));

		mvc.perform(get("/api/admin/barbers/{id}", SAJIB).with(user("owner")))
			.andExpect(jsonPath("$.leave", hasSize(1)));
	}

	@Test
	void existingLeaveCanBeExtendedInPlace_A2() throws Exception {
		jdbc.update("INSERT INTO barber_leave (barber_id, start_date, end_date) VALUES (?::uuid, ?, ?)", SAJIB,
				LocalDate.parse("2026-12-20"), LocalDate.parse("2026-12-20"));

		mvc.perform(update(SAJIB, body("\"FRIDAY\"", "[]", """
				[{"start": "2026-12-20", "end": "2026-12-22"}]""")))
			.andExpect(status().isOk());
		entityManager.clear();

		mvc.perform(get("/api/admin/barbers/{id}", SAJIB).with(user("owner")))
			.andExpect(jsonPath("$.leave", hasSize(1)))
			.andExpect(jsonPath("$.leave[0].start").value("2026-12-20"))
			.andExpect(jsonPath("$.leave[0].end").value("2026-12-22"));
	}

	@Test
	void leaveThatHitsUpcomingBookingsIs409WithTheBookings_A2() throws Exception {
		UUID bookingId = UUID.randomUUID();
		bookings.clashes.add(new ConflictingBooking(bookingId, "BK-4821", Instant.parse("2026-12-20T05:00:00Z"),
				"Arif"));

		mvc.perform(update(SAJIB, body("\"FRIDAY\"", "[]", """
				[{"start": "2026-12-20", "end": "2026-12-21"}]""")))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("LEAVE_CLASHES_WITH_BOOKINGS"))
			.andExpect(jsonPath("$.bookings", hasSize(1)))
			.andExpect(jsonPath("$.bookings[0].id").value(bookingId.toString()))
			.andExpect(jsonPath("$.bookings[0].code").value("BK-4821"))
			.andExpect(jsonPath("$.bookings[0].start").value("2026-12-20T05:00:00Z"))
			.andExpect(jsonPath("$.bookings[0].customerName").value("Arif"));

		mvc.perform(get("/api/admin/barbers/{id}", SAJIB).with(user("owner")))
			.andExpect(jsonPath("$.leave", hasSize(0)));
	}

	@Test
	void onlyNewlyAddedLeaveIsCheckedForBookings_A2() throws Exception {
		jdbc.update("INSERT INTO barber_leave (barber_id, start_date, end_date) VALUES (?::uuid, ?, ?)", SAJIB,
				LocalDate.parse("2026-12-20"), LocalDate.parse("2026-12-20"));

		mvc.perform(update(SAJIB, body("\"FRIDAY\"", "[]", """
				[{"start": "2026-12-20", "end": "2026-12-20"}, {"start": "2026-12-24", "end": "2026-12-25"}]""")))
			.andExpect(status().isOk());

		org.assertj.core.api.Assertions.assertThat(bookings.calls)
			.containsExactly(UUID.fromString(SAJIB) + " 2026-12-24..2026-12-25");
	}

	// ------------------------------------------------------------------ validation

	@Test
	void hoursMustEndAfterTheyStart_A2() throws Exception {
		mvc.perform(update(KARIM, body(null, """
				[{"day": "MONDAY", "start": "18:00", "end": "10:00"}]""", "[]")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[0].field").value("weeklyHours[0].end"));
	}

	@Test
	void hoursOnTheSameDayMayNotOverlap_A2() throws Exception {
		mvc.perform(update(KARIM, body(null, """
				[{"day": "MONDAY", "start": "10:00", "end": "14:00"},
				 {"day": "MONDAY", "start": "13:00", "end": "18:00"}]""", "[]")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[0].field").value("weeklyHours[1]"));
	}

	@Test
	void touchingHoursOnTheSameDayAreFine_A2() throws Exception {
		mvc.perform(update(KARIM, body(null, """
				[{"day": "MONDAY", "start": "10:00", "end": "14:00"},
				 {"day": "MONDAY", "start": "14:00", "end": "18:00"},
				 {"day": "TUESDAY", "start": "10:00", "end": "14:00"}]""", "[]")))
			.andExpect(status().isOk());
	}

	@Test
	void noHoursOnTheWeeklyOffDay_A2() throws Exception {
		mvc.perform(update(KARIM, body("\"MONDAY\"", """
				[{"day": "MONDAY", "start": "10:00", "end": "14:00"}]""", "[]")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("weeklyHours[0].day"));
	}

	@Test
	void leaveMustNotEndBeforeItStarts_A2() throws Exception {
		mvc.perform(update(KARIM, body(null, "[]", """
				[{"start": "2026-12-22", "end": "2026-12-21"}]""")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("leave[0].end"));
	}

	@Test
	void leaveRangesMayNotOverlap_A2() throws Exception {
		mvc.perform(update(KARIM, body(null, "[]", """
				[{"start": "2026-12-20", "end": "2026-12-22"}, {"start": "2026-12-22", "end": "2026-12-23"}]""")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("leave[1]"));
	}

	@Test
	void nameIsRequired_A2() throws Exception {
		mvc.perform(put("/api/admin/barbers/{id}", KARIM).with(user("owner")).with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"name": " ", "active": true, "displayOrder": 1, "offDay": null, "weeklyHours": [], "leave": []}"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[0].field").value("name"));
	}

	@Test
	void timesMustBeHoursAndMinutes_A2() throws Exception {
		mvc.perform(update(KARIM, body(null, """
				[{"day": "MONDAY", "start": "10am", "end": "14:00"}]""", "[]")))
			.andExpect(status().isBadRequest());
	}

	@Test
	void updateOfUnknownBarberIs404() throws Exception {
		mvc.perform(update(UUID.randomUUID().toString(), body(null, "[]", "[]")))
			.andExpect(status().isNotFound());
	}

	// ------------------------------------------------------------------ security

	@Test
	void adminEndpointsNeedLogin_A8() throws Exception {
		mvc.perform(get("/api/admin/barbers"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
		mvc.perform(get("/api/admin/barbers/{id}", KARIM))
			.andExpect(status().isUnauthorized());
		mvc.perform(put("/api/admin/barbers/{id}", KARIM).with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content(body(null, "[]", "[]")))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void updateNeedsTheCsrfToken_A8() throws Exception {
		mvc.perform(put("/api/admin/barbers/{id}", KARIM).with(user("owner"))
			.contentType(MediaType.APPLICATION_JSON)
			.content(body(null, "[]", "[]")))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));

		mvc.perform(get("/api/admin/barbers/{id}", KARIM).with(user("owner")))
			.andExpect(jsonPath("$.offDay").value("FRIDAY"));
	}

	// ------------------------------------------------------------------ helpers

	private MockHttpServletRequestBuilder update(String id, String json) {
		return put("/api/admin/barbers/{id}", id).with(user("owner"))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content(json);
	}

	private static String body(String offDayJson, String hoursJson, String leaveJson) {
		return """
				{"name": "Karim", "active": true, "displayOrder": 2, "offDay": %s,
				 "weeklyHours": %s, "leave": %s}""".formatted(offDayJson, hoursJson, leaveJson);
	}

	private void insertBarber(UUID id, String name, boolean active, int order) {
		jdbc.update("INSERT INTO barber (id, salon_id, name, active, display_order) VALUES (?, ?::uuid, ?, ?, ?)", id,
				SALON_ID, name, active, order);
	}

	/** Stands in for booking's adapter (backlog 2.6). The configuration class itself is the bean. */
	@TestConfiguration(proxyBeanMethods = false)
	static class StubBookings implements UpcomingBookingsCheck {

		final List<ConflictingBooking> clashes = new ArrayList<>();

		final List<String> calls = new ArrayList<>();

		@Override
		public List<ConflictingBooking> upcomingBookings(UUID barberId, LocalDate firstDate, LocalDate lastDate) {
			calls.add(barberId + " " + firstDate + ".." + lastDate);
			return List.copyOf(clashes);
		}

		@Override
		public List<ConflictingBooking> bookingsOverlapping(UUID barberId, Instant start, Instant end) {
			return List.of();
		}

	}

}
