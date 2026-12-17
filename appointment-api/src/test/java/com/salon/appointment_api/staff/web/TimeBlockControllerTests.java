package com.salon.appointment_api.staff.web;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.salon.appointment_api.TestcontainersConfiguration;
import com.salon.appointment_api.staff.Barbers;
import com.salon.appointment_api.staff.BlockedWindow;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Time blocks (A7, backlog 2.3) against the real database. Each test runs in a transaction that
 * is rolled back. The salon zone is Asia/Dhaka (UTC+6): 15:00 local is 09:00Z. 2026-12-23 is a
 * Wednesday, when Sajib works 14:00–21:00.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, TimeBlockControllerTests.StubBookings.class })
@Transactional
class TimeBlockControllerTests {

	static final UUID SALON = UUID.fromString("00000000-0000-0000-0000-000000000001");

	static final String RAHIM = "00000000-0000-0000-0000-0000000000b1";

	static final String SAJIB = "00000000-0000-0000-0000-0000000000b3";

	static final LocalDate WEDNESDAY = LocalDate.parse("2026-12-23");

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	StubBookings bookings;

	@Autowired
	Barbers barbers;

	@Autowired
	EntityManager entityManager;

	@AfterEach
	void clearStub() {
		bookings.clashes.clear();
		bookings.calls.clear();
	}

	// ------------------------------------------------------------------ create

	@Test
	void createsABlockAndReturnsIt_A7() throws Exception {
		mvc.perform(create(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "\"Lunch\"")))
			.andExpect(status().isCreated())
			.andExpect(header().string("Location", matchesPattern("/api/admin/blocks/[0-9a-f-]{36}")))
			.andExpect(jsonPath("$.id").isNotEmpty())
			.andExpect(jsonPath("$.barberId").value(SAJIB))
			.andExpect(jsonPath("$.start").value("2026-12-23T09:00:00Z"))
			.andExpect(jsonPath("$.end").value("2026-12-23T09:45:00Z"))
			.andExpect(jsonPath("$.reason").value("Lunch"));
	}

	@Test
	void blockIsStoredAsSalonLocalDateAndWallClockTimes_A7() throws Exception {
		mvc.perform(create(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "\"Lunch\"")))
			.andExpect(status().isCreated());

		assertThat(jdbc.queryForObject(
				"SELECT block_date::text || ' ' || start_time::text || '-' || end_time::text || ' ' || salon_id::text"
						+ " FROM barber_time_block WHERE barber_id = ?::uuid",
				String.class, SAJIB))
			.isEqualTo("2026-12-23 15:00:00-15:45:00 " + SALON);

		entityManager.clear();
		mvc.perform(get("/api/admin/blocks").param("date", "2026-12-23").with(user("owner")))
			.andExpect(jsonPath("$[0].start").value("2026-12-23T09:00:00Z"))
			.andExpect(jsonPath("$[0].end").value("2026-12-23T09:45:00Z"));
	}

	@Test
	void reasonIsOptional_A7() throws Exception {
		mvc.perform(create(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "null")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.reason").doesNotExist());
		mvc.perform(create("""
				{"barberId": "%s", "start": "2026-12-23T10:00:00Z", "end": "2026-12-23T10:30:00Z"}""".formatted(SAJIB)))
			.andExpect(status().isCreated());
		mvc.perform(create(block(SAJIB, "2026-12-23T11:00:00Z", "2026-12-23T11:30:00Z", "\"  \"")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.reason").doesNotExist());
	}

	@Test
	void blockOutsideWorkingHoursIsAllowed_A7() throws Exception {
		// 08:00–09:00 local, before Sajib starts at 14:00: harmless.
		mvc.perform(create(block(SAJIB, "2026-12-23T02:00:00Z", "2026-12-23T03:00:00Z", "\"Errand\"")))
			.andExpect(status().isCreated());
	}

	// ------------------------------------------------------------------ the schedule query

	@Test
	void blocksShowInTheBarbersScheduleForThatDateOnly_A7_BR2() throws Exception {
		mvc.perform(create(block(SAJIB, "2026-12-23T12:00:00Z", "2026-12-23T12:30:00Z", "\"Errand\"")))
			.andExpect(status().isCreated());
		mvc.perform(create(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "\"Lunch\"")))
			.andExpect(status().isCreated());
		mvc.perform(create(block(SAJIB, "2026-12-24T09:00:00Z", "2026-12-24T09:45:00Z", "\"Lunch\"")))
			.andExpect(status().isCreated());
		mvc.perform(create(block(RAHIM, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "\"Lunch\"")))
			.andExpect(status().isCreated());

		assertThat(barbers.schedule(SALON, UUID.fromString(SAJIB), WEDNESDAY).orElseThrow().timeBlocks())
			.containsExactly(new BlockedWindow(LocalTime.of(15, 0), LocalTime.of(15, 45)),
					new BlockedWindow(LocalTime.of(18, 0), LocalTime.of(18, 30)));
		assertThat(barbers.schedule(SALON, UUID.fromString(SAJIB), WEDNESDAY.plusDays(2)).orElseThrow().timeBlocks())
			.isEmpty();
	}

	// ------------------------------------------------------------------ validation

	@Test
	void endMustBeAfterStart_A7() throws Exception {
		mvc.perform(create(block(SAJIB, "2026-12-23T09:45:00Z", "2026-12-23T09:00:00Z", "\"Lunch\"")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[0].field").value("end"));
		mvc.perform(create(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:00:00Z", "\"Lunch\"")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("end"));
	}

	@Test
	void blockMustStayWithinOneSalonDay_A7() throws Exception {
		// 23:30 to 00:30 in Dhaka: the same UTC date, but two salon dates.
		mvc.perform(create(block(SAJIB, "2026-12-23T17:30:00Z", "2026-12-23T18:30:00Z", "null")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("end"))
			.andExpect(jsonPath("$.errors[0].message").value("must be on the same day as start"));
	}

	@Test
	void timesMustBeOnAWholeMinute_A7() throws Exception {
		mvc.perform(create(block(SAJIB, "2026-12-23T09:00:30Z", "2026-12-23T09:45:00Z", "null")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("start"));
	}

	@Test
	void barberStartAndEndAreRequired_A7() throws Exception {
		mvc.perform(create("""
				{"reason": "Lunch"}"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[*].field").value(org.hamcrest.Matchers.containsInAnyOrder("barberId", "start", "end")));
	}

	@Test
	void reasonIsAtMost100Characters_A7() throws Exception {
		mvc.perform(create(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "\"" + "x".repeat(101) + "\"")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("reason"));
	}

	@Test
	void unknownBarberIs404_A7() throws Exception {
		mvc.perform(create(block(UUID.randomUUID().toString(), "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "null")))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void anotherSalonsBarberIs404_A7() throws Exception {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO barber (id, salon_id, name, active, display_order) VALUES (?, ?, 'Elsewhere', true, 0)",
				id, UUID.randomUUID());

		mvc.perform(create(block(id.toString(), "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "null")))
			.andExpect(status().isNotFound());
	}

	// ------------------------------------------------------------------ overlapping blocks

	@Test
	void overlappingBlockOfTheSameBarberIs409WithTheBlockInTheWay_A7() throws Exception {
		mvc.perform(create(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "\"Lunch\"")))
			.andExpect(status().isCreated());

		mvc.perform(create(block(SAJIB, "2026-12-23T09:30:00Z", "2026-12-23T10:00:00Z", "\"Errand\"")))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("BLOCK_OVERLAPS_BLOCK"))
			.andExpect(jsonPath("$.blocks", hasSize(1)))
			.andExpect(jsonPath("$.blocks[0].start").value("2026-12-23T09:00:00Z"))
			.andExpect(jsonPath("$.blocks[0].reason").value("Lunch"));

		assertThat(jdbc.queryForObject("SELECT count(*) FROM barber_time_block WHERE barber_id = ?::uuid",
				Integer.class, SAJIB)).isEqualTo(1);
	}

	@Test
	void touchingBlocksAndOtherBarbersBlocksAreFine_A7() throws Exception {
		mvc.perform(create(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "\"Lunch\"")))
			.andExpect(status().isCreated());
		mvc.perform(create(block(SAJIB, "2026-12-23T09:45:00Z", "2026-12-23T10:00:00Z", "\"Errand\"")))
			.andExpect(status().isCreated());
		mvc.perform(create(block(RAHIM, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "\"Lunch\"")))
			.andExpect(status().isCreated());
	}

	@Test
	void databaseRejectsOverlappingBlocksOfOneBarber_A7() {
		String insert = "INSERT INTO barber_time_block (id, salon_id, barber_id, block_date, start_time, end_time)"
				+ " VALUES (?, ?, ?::uuid, DATE '2026-12-23', ?::time, ?::time)";
		jdbc.update(insert, UUID.randomUUID(), SALON, SAJIB, "15:00", "15:45");
		jdbc.update(insert, UUID.randomUUID(), SALON, SAJIB, "15:45", "16:00");
		jdbc.update(insert, UUID.randomUUID(), SALON, RAHIM, "15:00", "15:45");

		assertThatThrownBy(() -> jdbc.update(insert, UUID.randomUUID(), SALON, SAJIB, "15:30", "15:50"))
			.isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageContaining("barber_time_block_no_overlap");
	}

	// ------------------------------------------------------------------ bookings in the way

	@Test
	void blockThatHitsBookingsIs409WithTheBookingsAndSavesNothing_A7() throws Exception {
		UUID bookingId = UUID.randomUUID();
		bookings.clashes.add(new ConflictingBooking(bookingId, "BK-4821", Instant.parse("2026-12-23T09:30:00Z"),
				"Sakib"));

		mvc.perform(create(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "\"Lunch\"")))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("BLOCK_CLASHES_WITH_BOOKINGS"))
			.andExpect(jsonPath("$.bookings", hasSize(1)))
			.andExpect(jsonPath("$.bookings[0].id").value(bookingId.toString()))
			.andExpect(jsonPath("$.bookings[0].code").value("BK-4821"))
			.andExpect(jsonPath("$.bookings[0].start").value("2026-12-23T09:30:00Z"))
			.andExpect(jsonPath("$.bookings[0].customerName").value("Sakib"));

		assertThat(bookings.calls)
			.containsExactly(SAJIB + " 2026-12-23T09:00:00Z..2026-12-23T09:45:00Z");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM barber_time_block", Integer.class)).isZero();
	}

	// ------------------------------------------------------------------ list and remove

	@Test
	void listsTheDaysBlocksByStartOptionallyForOneBarber_A7() throws Exception {
		mvc.perform(create(block(SAJIB, "2026-12-23T12:00:00Z", "2026-12-23T12:30:00Z", "\"Errand\"")));
		mvc.perform(create(block(RAHIM, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "\"Lunch\"")));
		mvc.perform(create(block(SAJIB, "2026-12-24T09:00:00Z", "2026-12-24T09:45:00Z", "\"Lunch\"")));

		mvc.perform(get("/api/admin/blocks").param("date", "2026-12-23").with(user("owner")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].barberId").value(contains(RAHIM, SAJIB)))
			.andExpect(jsonPath("$[1].reason").value("Errand"));
		mvc.perform(get("/api/admin/blocks").param("date", "2026-12-23").param("barberId", SAJIB).with(user("owner")))
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].start").value("2026-12-23T12:00:00Z"));
	}

	@Test
	void removingABlockFreesTheTime_A7() throws Exception {
		String location = mvc.perform(create(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "null")))
			.andReturn()
			.getResponse()
			.getHeader("Location");

		mvc.perform(delete(location).with(user("owner")).with(csrf()))
			.andExpect(status().isNoContent());

		assertThat(barbers.schedule(SALON, UUID.fromString(SAJIB), WEDNESDAY).orElseThrow().timeBlocks()).isEmpty();
		mvc.perform(create(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "null")))
			.andExpect(status().isCreated());
	}

	@Test
	void removingAnUnknownBlockIs404_A7() throws Exception {
		mvc.perform(delete("/api/admin/blocks/{id}", UUID.randomUUID()).with(user("owner")).with(csrf()))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	// ------------------------------------------------------------------ security

	@Test
	void blockEndpointsNeedLogin_A8() throws Exception {
		mvc.perform(post("/api/admin/blocks").with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "null")))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
		mvc.perform(get("/api/admin/blocks").param("date", "2026-12-23"))
			.andExpect(status().isUnauthorized());
		mvc.perform(delete("/api/admin/blocks/{id}", UUID.randomUUID()).with(csrf()))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void writesNeedTheCsrfToken_A8() throws Exception {
		mvc.perform(post("/api/admin/blocks").with(user("owner"))
			.contentType(MediaType.APPLICATION_JSON)
			.content(block(SAJIB, "2026-12-23T09:00:00Z", "2026-12-23T09:45:00Z", "null")))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
		mvc.perform(delete("/api/admin/blocks/{id}", UUID.randomUUID()).with(user("owner")))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));

		assertThat(jdbc.queryForObject("SELECT count(*) FROM barber_time_block", Integer.class)).isZero();
	}

	// ------------------------------------------------------------------ helpers

	private MockHttpServletRequestBuilder create(String json) {
		return post("/api/admin/blocks").with(user("owner"))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content(json);
	}

	private static String block(String barberId, String start, String end, String reasonJson) {
		return """
				{"barberId": "%s", "start": "%s", "end": "%s", "reason": %s}""".formatted(barberId, start, end,
				reasonJson);
	}

	/** Stands in for booking's adapter (backlog 2.6). The configuration class itself is the bean. */
	@TestConfiguration(proxyBeanMethods = false)
	static class StubBookings implements UpcomingBookingsCheck {

		final List<ConflictingBooking> clashes = new ArrayList<>();

		final List<String> calls = new ArrayList<>();

		@Override
		public List<ConflictingBooking> upcomingBookings(UUID barberId, LocalDate firstDate, LocalDate lastDate) {
			return List.of();
		}

		@Override
		public List<ConflictingBooking> bookingsOverlapping(UUID barberId, Instant start, Instant end) {
			calls.add(barberId + " " + start + ".." + end);
			return List.copyOf(clashes);
		}

	}

}
