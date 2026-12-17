package com.salon.appointment_api.catalog.web;

import java.util.List;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import com.salon.appointment_api.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Service catalog over HTTP (A1, C1): the public list and the owner's CRUD, against the real
 * database with the V3 seed. Tests share one database, so each creates its own services and
 * only reads the seeded ones.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ServiceControllerTests {

	static final String SALON_ID = "00000000-0000-0000-0000-000000000001";

	static final List<String> SEEDED_EN = List.of("Haircut", "Beard trim", "Haircut + beard", "Clean shave", "Facial");

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	// ------------------------------------------------------------ public list (C1)

	@Test
	void publicListShowsSeededServicesInDisplayOrder_C1() throws Exception {
		String body = mvc.perform(get("/api/public/services"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].name.en").value("Haircut"))
			.andExpect(jsonPath("$[0].name.bn").value("চুল কাটা"))
			.andExpect(jsonPath("$[0].price").value("300.00"))
			.andExpect(jsonPath("$[0].durationMin").value(30))
			.andExpect(jsonPath("$[0].id").isString())
			.andExpect(jsonPath("$[0].active").doesNotExist())
			.andExpect(jsonPath("$[0].salonId").doesNotExist())
			.andReturn().getResponse().getContentAsString();

		List<String> names = JsonPath.read(body, "$[*].name.en");
		assertThat(names).startsWith(SEEDED_EN.toArray(String[]::new));
	}

	@Test
	void publicListHidesInactiveServices_C1_A1() throws Exception {
		String id = create(input("Hidden " + UUID.randomUUID(), "লুকানো", "100.00", 15, false));

		mvc.perform(get("/api/public/services"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].id", not(hasItem(id))));
	}

	@Test
	void publicListShowsNewActiveServiceAfterTheExistingOnes_C1() throws Exception {
		String id = create(input("Hair colour", "চুল রং", "800.00", 60, true));

		String body = mvc.perform(get("/api/public/services")).andReturn().getResponse().getContentAsString();
		List<String> ids = JsonPath.read(body, "$[*].id");
		assertThat(ids).contains(id);
		assertThat(ids.indexOf(id)).isGreaterThanOrEqualTo(SEEDED_EN.size());
	}

	@Test
	void publicListShowsOnlyThisSalonsServices_C1() throws Exception {
		UUID otherSalonService = UUID.randomUUID();
		jdbc.update("""
				INSERT INTO service (id, salon_id, name_bn, name_en, duration_min, price, active, display_order)
				VALUES (?, ?, 'অন্য', 'Other salon', 30, 100.00, true, 0)""", otherSalonService, UUID.randomUUID());

		mvc.perform(get("/api/public/services"))
			.andExpect(jsonPath("$[*].id", not(hasItem(otherSalonService.toString()))));
		mvc.perform(get("/api/admin/services/" + otherSalonService).with(owner()))
			.andExpect(status().isNotFound());
	}

	@Test
	void publicListNeedsNoLogin_C1() throws Exception {
		mvc.perform(get("/api/public/services")).andExpect(status().isOk());
	}

	// ------------------------------------------------------------ admin CRUD (A1)

	@Test
	void ownerCreatesServiceAndGetsItBack_A1() throws Exception {
		String location = mvc.perform(write(post("/api/admin/services"),
				input("Head massage", "মাথা ম্যাসাজ", "250.5", 20, true)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.name.en").value("Head massage"))
			.andExpect(jsonPath("$.name.bn").value("মাথা ম্যাসাজ"))
			.andExpect(jsonPath("$.price").value("250.50"))
			.andExpect(jsonPath("$.durationMin").value(20))
			.andExpect(jsonPath("$.active").value(true))
			.andReturn().getResponse().getHeader("Location");

		assertThat(location).startsWith("/api/admin/services/");
		mvc.perform(get(location).with(owner()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name.en").value("Head massage"))
			.andExpect(jsonPath("$.price").value("250.50"));
	}

	@Test
	void ownerUpdatesNamePriceAndDuration_A1() throws Exception {
		String id = create(input("Kids cut", "শিশুদের চুল কাটা", "200.00", 30, true));

		mvc.perform(write(put("/api/admin/services/" + id), input("Kids haircut", "বাচ্চাদের চুল কাটা", "220.00", 45, true)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.name.en").value("Kids haircut"))
			.andExpect(jsonPath("$.name.bn").value("বাচ্চাদের চুল কাটা"))
			.andExpect(jsonPath("$.price").value("220.00"))
			.andExpect(jsonPath("$.durationMin").value(45));

		mvc.perform(get("/api/public/services"))
			.andExpect(jsonPath("$[?(@.id == '" + id + "')].price").value(hasItem("220.00")));
	}

	@Test
	void ownerDeactivatesAndReactivatesService_A1() throws Exception {
		String id = create(input("Hot towel", "গরম তোয়ালে", "100.00", 15, true));

		mvc.perform(write(put("/api/admin/services/" + id), input("Hot towel", "গরম তোয়ালে", "100.00", 15, false)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.active").value(false));
		mvc.perform(get("/api/public/services")).andExpect(jsonPath("$[*].id", not(hasItem(id))));
		mvc.perform(get("/api/admin/services").with(owner()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[?(@.id == '" + id + "')].active").value(hasItem(false)));

		mvc.perform(write(put("/api/admin/services/" + id), input("Hot towel", "গরম তোয়ালে", "100.00", 15, true)))
			.andExpect(status().isOk());
		mvc.perform(get("/api/public/services")).andExpect(jsonPath("$[*].id", hasItem(id)));
	}

	@Test
	void adminListIncludesInactiveServicesInDisplayOrder_A1() throws Exception {
		String id = create(input("Retired " + UUID.randomUUID(), "পুরনো", "100.00", 15, false));

		String body = mvc.perform(get("/api/admin/services").with(owner()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].id", hasItem(id)))
			.andReturn().getResponse().getContentAsString();
		List<String> names = JsonPath.read(body, "$[*].name.en");
		assertThat(names).startsWith(SEEDED_EN.toArray(String[]::new));
	}

	@Test
	void unknownServiceIs404_A1() throws Exception {
		String unknown = UUID.randomUUID().toString();
		mvc.perform(get("/api/admin/services/" + unknown).with(owner()))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
		mvc.perform(write(put("/api/admin/services/" + unknown), input("X", "এক্স", "1.00", 15, true)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void thereIsNoHardDelete_A1() throws Exception {
		String id = create(input("Keep me", "রাখুন", "100.00", 15, true));
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
			.delete("/api/admin/services/" + id).with(owner()).with(csrf()))
			.andExpect(status().isMethodNotAllowed());
	}

	// ------------------------------------------------------------ validation

	@Test
	void rejectsMissingOrBlankNames_A1() throws Exception {
		expectInvalid("""
				{"name":{"bn":" ","en":""},"price":"100.00","durationMin":30,"active":true}""", "name.bn", "name.en");
		expectInvalid("""
				{"price":"100.00","durationMin":30,"active":true}""", "name");
	}

	@Test
	void rejectsNonPositiveDuration_A1() throws Exception {
		expectInvalid(input("A", "অ", "100.00", 0, true), "durationMin");
		expectInvalid(input("A", "অ", "100.00", -15, true), "durationMin");
	}

	@Test
	void rejectsNegativePriceOrMoreThanTwoDecimals_A1() throws Exception {
		expectInvalid(input("A", "অ", "-1.00", 30, true), "price");
		expectInvalid(input("A", "অ", "10.005", 30, true), "price");
	}

	@Test
	void acceptsFreeService_A1() throws Exception {
		mvc.perform(write(post("/api/admin/services"), input("Consultation", "পরামর্শ", "0", 15, true)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.price").value("0.00"));
	}

	@Test
	void rejectsMissingPriceDurationAndActive_A1() throws Exception {
		expectInvalid("""
				{"name":{"bn":"অ","en":"A"}}""", "price", "durationMin", "active");
	}

	@Test
	void updateIsValidatedToo_A1() throws Exception {
		String id = create(input("Valid", "বৈধ", "100.00", 15, true));
		mvc.perform(write(put("/api/admin/services/" + id), input("Valid", "", "100.00", 15, true)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[*].field", hasItem("name.bn")));
	}

	// ------------------------------------------------------------ security (A8)

	@Test
	void adminEndpointsNeedLogin_A8() throws Exception {
		mvc.perform(get("/api/admin/services")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/admin/services/" + UUID.randomUUID())).andExpect(status().isUnauthorized());
		mvc.perform(post("/api/admin/services").with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(input("A", "অ", "1.00", 15, true)))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void writesNeedCsrfToken_A8() throws Exception {
		mvc.perform(post("/api/admin/services").with(owner())
				.contentType(MediaType.APPLICATION_JSON)
				.content(input("No token", "টোকেন নেই", "1.00", 15, true)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));

		String id = create(input("Token test", "টোকেন", "1.00", 15, true));
		mvc.perform(put("/api/admin/services/" + id).with(owner())
				.contentType(MediaType.APPLICATION_JSON)
				.content(input("Token test", "টোকেন", "1.00", 15, false)))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/public/services")).andExpect(jsonPath("$[*].id", hasItem(id)));
	}

	// ------------------------------------------------------------ helpers

	private String create(String json) throws Exception {
		String body = mvc.perform(write(post("/api/admin/services"), json))
			.andExpect(status().isCreated())
			.andExpect(header().exists("Location"))
			.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.id");
	}

	private void expectInvalid(String json, String... fields) throws Exception {
		var result = mvc.perform(write(post("/api/admin/services"), json))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
		for (String field : fields) {
			result.andExpect(jsonPath("$.errors[*].field", hasItem(field)));
		}
	}

	private MockHttpServletRequestBuilder write(MockHttpServletRequestBuilder request, String json) {
		return request.with(owner()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json);
	}

	private static org.springframework.test.web.servlet.request.RequestPostProcessor owner() {
		return user("01711111111").roles("OWNER");
	}

	private static String input(String en, String bn, String price, int durationMin, boolean active) {
		return """
				{"name":{"bn":"%s","en":"%s"},"price":"%s","durationMin":%d,"active":%b}"""
			.formatted(bn, en, price, durationMin, active);
	}

}
