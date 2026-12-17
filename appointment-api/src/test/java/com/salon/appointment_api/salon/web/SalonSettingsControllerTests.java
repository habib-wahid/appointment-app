package com.salon.appointment_api.salon.web;

import com.salon.appointment_api.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@code GET /api/public/salon} and {@code GET/PUT /api/admin/settings} (A3) against the real
 * security setup and PostgreSQL. Tests that change settings roll back (MockMvc runs in the
 * test's thread and transaction).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SalonSettingsControllerTests {

	/** A valid PUT body that differs from the seeded defaults in every field. */
	static final String VALID_UPDATE = """
			{
			  "openingHours": [
			    {"day": "SATURDAY", "open": "09:00", "close": "20:00"},
			    {"day": "SUNDAY", "open": "09:00", "close": "20:00"},
			    {"day": "MONDAY", "open": "09:00", "close": "20:00"},
			    {"day": "TUESDAY", "open": "09:00", "close": "20:00"},
			    {"day": "WEDNESDAY", "open": "09:00", "close": "20:00"},
			    {"day": "THURSDAY", "open": "09:00", "close": "20:00"},
			    {"day": "FRIDAY", "open": "15:00", "close": "21:30"}
			  ],
			  "holidays": ["2027-03-21", "2027-03-20"],
			  "slotIntervalMin": 15,
			  "bufferMin": 10,
			  "bookingWindowDays": 14,
			  "minNoticeMin": 60,
			  "cancelCutoffMin": 120,
			  "maxUpcomingPerPhone": 3,
			  "noShowGraceMin": 20
			}
			""";

	@Autowired
	MockMvc mvc;

	// ---------------------------------------------------------------- public

	@Test
	void publicSalonIsOpenWithoutLogin_A3() throws Exception {
		mvc.perform(get("/api/public/salon"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("[SALON NAME]"))
			.andExpect(jsonPath("$.phone").value("[SALON PHONE]"))
			.andExpect(jsonPath("$.timezone").value("Asia/Dhaka"))
			.andExpect(jsonPath("$.openingHours", hasSize(7)))
			.andExpect(jsonPath("$.openingHours[0].day").value("SATURDAY"))
			.andExpect(jsonPath("$.openingHours[0].open").value("10:00"))
			.andExpect(jsonPath("$.openingHours[0].close").value("21:00"))
			.andExpect(jsonPath("$.openingHours[6].day").value("FRIDAY"))
			.andExpect(jsonPath("$.openingHours[6].open", nullValue()))
			.andExpect(jsonPath("$.openingHours[6].close", nullValue()))
			.andExpect(jsonPath("$.bookingWindowDays").value(7))
			.andExpect(jsonPath("$.minNoticeMin").value(30))
			.andExpect(jsonPath("$.cancelCutoffMin").value(60));
	}

	@Test
	void publicSalonDoesNotExposeOwnerOnlySettings_A3() throws Exception {
		mvc.perform(get("/api/public/salon"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.maxUpcomingPerPhone").doesNotExist())
			.andExpect(jsonPath("$.noShowGraceMin").doesNotExist());
	}

	// ---------------------------------------------------------------- admin: auth

	@Test
	void settingsNeedLogin_A8() throws Exception {
		mvc.perform(get("/api/admin/settings"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	@Test
	void updatingSettingsNeedsLogin_A8() throws Exception {
		mvc.perform(putSettings(VALID_UPDATE).with(csrf()))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
	}

	@Test
	@WithMockUser
	void updatingSettingsNeedsTheCsrfHeader_A8() throws Exception {
		mvc.perform(putSettings(VALID_UPDATE))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
	}

	// ---------------------------------------------------------------- admin: read and update

	@Test
	@WithMockUser
	void ownerSeesSeededDefaults_A3_BR3_BR4_BR5_BR6_BR7_BR10_BR11() throws Exception {
		mvc.perform(get("/api/admin/settings"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.openingHours", hasSize(7)))
			.andExpect(jsonPath("$.openingHours[*].day").value(contains("SATURDAY", "SUNDAY", "MONDAY", "TUESDAY",
					"WEDNESDAY", "THURSDAY", "FRIDAY")))
			.andExpect(jsonPath("$.openingHours[6].open", nullValue()))
			.andExpect(jsonPath("$.holidays", hasSize(0)))
			.andExpect(jsonPath("$.slotIntervalMin").value(30))
			.andExpect(jsonPath("$.bufferMin").value(5))
			.andExpect(jsonPath("$.bookingWindowDays").value(7))
			.andExpect(jsonPath("$.minNoticeMin").value(30))
			.andExpect(jsonPath("$.cancelCutoffMin").value(60))
			.andExpect(jsonPath("$.maxUpcomingPerPhone").value(2))
			.andExpect(jsonPath("$.noShowGraceMin").value(15));
	}

	@Test
	@WithMockUser
	@Transactional
	void ownerUpdatesSettingsAndTheyPersist_A3() throws Exception {
		mvc.perform(putSettings(VALID_UPDATE).with(csrf()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.slotIntervalMin").value(15))
			.andExpect(jsonPath("$.holidays").value(contains("2027-03-20", "2027-03-21")));

		mvc.perform(get("/api/admin/settings"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.openingHours[0].open").value("09:00"))
			.andExpect(jsonPath("$.openingHours[0].close").value("20:00"))
			.andExpect(jsonPath("$.openingHours[6].day").value("FRIDAY"))
			.andExpect(jsonPath("$.openingHours[6].open").value("15:00"))
			.andExpect(jsonPath("$.openingHours[6].close").value("21:30"))
			.andExpect(jsonPath("$.holidays").value(contains("2027-03-20", "2027-03-21")))
			.andExpect(jsonPath("$.slotIntervalMin").value(15))
			.andExpect(jsonPath("$.bufferMin").value(10))
			.andExpect(jsonPath("$.bookingWindowDays").value(14))
			.andExpect(jsonPath("$.minNoticeMin").value(60))
			.andExpect(jsonPath("$.cancelCutoffMin").value(120))
			.andExpect(jsonPath("$.maxUpcomingPerPhone").value(3))
			.andExpect(jsonPath("$.noShowGraceMin").value(20));

		mvc.perform(get("/api/public/salon"))
			.andExpect(jsonPath("$.bookingWindowDays").value(14))
			.andExpect(jsonPath("$.minNoticeMin").value(60))
			.andExpect(jsonPath("$.cancelCutoffMin").value(120));
	}

	@Test
	@WithMockUser
	@Transactional
	void ownerCanCloseADay_A3() throws Exception {
		String body = VALID_UPDATE.replace("{\"day\": \"FRIDAY\", \"open\": \"15:00\", \"close\": \"21:30\"}",
				"{\"day\": \"FRIDAY\", \"open\": null, \"close\": null}");

		mvc.perform(putSettings(body).with(csrf()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.openingHours[6].day").value("FRIDAY"))
			.andExpect(jsonPath("$.openingHours[6].open", nullValue()))
			.andExpect(jsonPath("$.openingHours[6].close", nullValue()));
	}

	// ---------------------------------------------------------------- admin: validation

	@Test
	@WithMockUser
	void rejectsSlotIntervalOtherThan15Or30_BR3() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"slotIntervalMin\": 15", "\"slotIntervalMin\": 20"),
				"slotIntervalMin");
	}

	@Test
	@WithMockUser
	void rejectsNegativeBuffer_BR4() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"bufferMin\": 10", "\"bufferMin\": -1"), "bufferMin");
	}

	@Test
	@WithMockUser
	void rejectsBookingWindowOfZeroDays_BR5() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"bookingWindowDays\": 14", "\"bookingWindowDays\": 0"),
				"bookingWindowDays");
	}

	@Test
	@WithMockUser
	void rejectsNegativeMinimumNotice_BR6() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"minNoticeMin\": 60", "\"minNoticeMin\": -5"), "minNoticeMin");
	}

	@Test
	@WithMockUser
	void rejectsCancelCutoffAboveTheLimit_BR7() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"cancelCutoffMin\": 120", "\"cancelCutoffMin\": 99999"),
				"cancelCutoffMin");
	}

	@Test
	@WithMockUser
	void rejectsPhoneLimitOfZero_BR10() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"maxUpcomingPerPhone\": 3", "\"maxUpcomingPerPhone\": 0"),
				"maxUpcomingPerPhone");
	}

	@Test
	@WithMockUser
	void rejectsNegativeNoShowGrace_BR11() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"noShowGraceMin\": 20", "\"noShowGraceMin\": -1"),
				"noShowGraceMin");
	}

	@Test
	@WithMockUser
	void rejectsValuesAboveTheUpperLimits_BR4_BR5_BR6_BR10_BR11() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"bufferMin\": 10", "\"bufferMin\": 61"), "bufferMin");
		expectFieldError(VALID_UPDATE.replace("\"bookingWindowDays\": 14", "\"bookingWindowDays\": 61"),
				"bookingWindowDays");
		expectFieldError(VALID_UPDATE.replace("\"minNoticeMin\": 60", "\"minNoticeMin\": 1441"), "minNoticeMin");
		expectFieldError(VALID_UPDATE.replace("\"maxUpcomingPerPhone\": 3", "\"maxUpcomingPerPhone\": 11"),
				"maxUpcomingPerPhone");
		expectFieldError(VALID_UPDATE.replace("\"noShowGraceMin\": 20", "\"noShowGraceMin\": 121"),
				"noShowGraceMin");
	}

	@Test
	@WithMockUser
	void rejectsTheSameHolidayTwice_A3() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"2027-03-21\", \"2027-03-20\"", "\"2027-03-20\", \"2027-03-20\""),
				"holidays");
	}

	@Test
	@WithMockUser
	void rejectsMissingRuleValue_A3() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"bufferMin\": 10,", ""), "bufferMin");
	}

	@Test
	@WithMockUser
	void rejectsClosingTimeBeforeOpeningTime_A3() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"open\": \"15:00\", \"close\": \"21:30\"",
				"\"open\": \"15:00\", \"close\": \"14:00\""), "openingHours[6].close");
	}

	@Test
	@WithMockUser
	void rejectsOpeningTimeWithoutClosingTime_A3() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"open\": \"15:00\", \"close\": \"21:30\"",
				"\"open\": \"15:00\", \"close\": null"), "openingHours[6]");
	}

	@Test
	@WithMockUser
	void rejectsMalformedTime_A3() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"close\": \"21:30\"", "\"close\": \"9pm\""),
				"openingHours[6].close");
	}

	@Test
	@WithMockUser
	void rejectsAWeekWithAMissingOrRepeatedDay_A3() throws Exception {
		expectFieldError(VALID_UPDATE.replace("\"day\": \"FRIDAY\"", "\"day\": \"MONDAY\""), "openingHours");
	}

	@Test
	@WithMockUser
	@Transactional
	void rejectedUpdateChangesNothing_A3() throws Exception {
		mvc.perform(putSettings(VALID_UPDATE.replace("\"slotIntervalMin\": 15", "\"slotIntervalMin\": 20"))
			.with(csrf())).andExpect(status().isBadRequest());

		mvc.perform(get("/api/admin/settings"))
			.andExpect(jsonPath("$.slotIntervalMin").value(30))
			.andExpect(jsonPath("$.bufferMin").value(5));
	}

	private void expectFieldError(String body, String field) throws Exception {
		mvc.perform(putSettings(body).with(csrf()))
			.andExpect(status().isBadRequest())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[*].field").value(hasItem(field)));
	}

	private static MockHttpServletRequestBuilder putSettings(String body) {
		return put("/api/admin/settings").contentType(MediaType.APPLICATION_JSON).content(body);
	}

}
