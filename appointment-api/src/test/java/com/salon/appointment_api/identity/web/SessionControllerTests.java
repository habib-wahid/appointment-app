package com.salon.appointment_api.identity.web;

import com.salon.appointment_api.TestcontainersConfiguration;
import com.salon.appointment_api.identity.internal.LoginAttemptLimiter;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"salon.owner.phone=" + SessionControllerTests.OWNER_PHONE,
		"salon.owner.password-hash=" + SessionControllerTests.TEST_ONLY_HASH,
		"salon.security.remember-me-key=test-only-remember-me-key" })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SessionControllerTests {

	static final String OWNER_PHONE = "01711111111";

	static final String PASSWORD = "test-only-password";

	/** BCrypt hash of {@link #PASSWORD}. Test only. */
	static final String TEST_ONLY_HASH = "$2y$10$LSo4sY0Od4PXD3OmxDffUOX52IZBrQslsu5TADBIjnR9RyagUlAs.";

	@Autowired
	MockMvc mvc;

	@Autowired
	LoginAttemptLimiter limiter;

	@BeforeEach
	void resetLimiter() {
		limiter.reset();
	}

	@Test
	void loginWithCorrectPasswordStartsSession_A8() throws Exception {
		MvcResult result = mvc.perform(login(OWNER_PHONE, PASSWORD, false).with(csrf()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.phone").value(OWNER_PHONE))
			.andExpect(cookie().doesNotExist("remember-me"))
			.andReturn();

		MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
		assertThat(session).isNotNull();

		mvc.perform(get("/api/admin/session").session(session))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.phone").value(OWNER_PHONE));
	}

	@Test
	void loginAcceptsInternationalPhoneFormat_A8() throws Exception {
		mvc.perform(login("+880 1711-111111", PASSWORD, false).with(csrf()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.phone").value(OWNER_PHONE));
	}

	@Test
	void wrongPasswordIs401Problem_A8() throws Exception {
		mvc.perform(login(OWNER_PHONE, "wrong", false).with(csrf()))
			.andExpect(status().isUnauthorized())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"))
			.andExpect(jsonPath("$.detail").value("The mobile number or password is wrong."));
	}

	@Test
	void unknownPhoneGetsTheSameAnswerAsWrongPassword_A8() throws Exception {
		String wrongPassword = mvc.perform(login(OWNER_PHONE, "wrong", false).with(csrf()))
			.andReturn().getResponse().getContentAsString();
		String unknownPhone = mvc.perform(login("01899999999", "wrong", false).with(csrf()))
			.andExpect(status().isUnauthorized())
			.andReturn().getResponse().getContentAsString();

		assertThat(unknownPhone).isEqualTo(wrongPassword);
	}

	@Test
	void repeatedFailuresForOnePhoneAreRateLimited_A8() throws Exception {
		for (int i = 0; i < 5; i++) {
			mvc.perform(login(OWNER_PHONE, "wrong", false).with(csrf())).andExpect(status().isUnauthorized());
		}

		// Even the right password is refused while the phone is locked.
		mvc.perform(login(OWNER_PHONE, PASSWORD, false).with(csrf()))
			.andExpect(status().isTooManyRequests())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("TOO_MANY_ATTEMPTS"))
			.andExpect(jsonPath("$.retryAfterSeconds").isNumber())
			.andExpect(header().exists("Retry-After"));
	}

	@Test
	void repeatedFailuresFromOneIpAreRateLimited_A8() throws Exception {
		for (int i = 0; i < 20; i++) {
			mvc.perform(login("018000000" + String.format("%02d", i), "wrong", false).with(csrf()))
				.andExpect(status().isUnauthorized());
		}

		mvc.perform(login("01899999999", "wrong", false).with(csrf()))
			.andExpect(status().isTooManyRequests());
		mvc.perform(login("01899999999", "wrong", false).with(csrf()).with(r -> {
			r.setRemoteAddr("10.9.9.9");
			return r;
		})).andExpect(status().isUnauthorized());
	}

	@Test
	void rememberMeMayBeOmitted_A8() throws Exception {
		mvc.perform(post("/api/admin/session").with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"phone\":\"%s\",\"password\":\"%s\"}".formatted(OWNER_PHONE, PASSWORD)))
			.andExpect(status().isOk())
			.andExpect(cookie().doesNotExist("remember-me"));
	}

	@Test
	void blankFieldsAre400Problem_A8() throws Exception {
		mvc.perform(post("/api/admin/session").with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"phone\":\"\",\"password\":\"\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
	}

	@Test
	void adminEndpointWithoutSessionIs401Problem_A8() throws Exception {
		mvc.perform(get("/api/admin/session"))
			.andExpect(status().isUnauthorized())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
		mvc.perform(get("/api/admin/today")).andExpect(status().isUnauthorized());
	}

	@Test
	void loginNeedsNoCsrfTokenSoTheFirstRequestWorks_A8() throws Exception {
		mvc.perform(login(OWNER_PHONE, PASSWORD, false))
			.andExpect(status().isOk());
	}

	@Test
	void publicWritesNeedNoCsrfToken() throws Exception {
		// No public endpoint exists yet: reaching MVC (404/405) instead of 403 proves CSRF did not block it.
		mvc.perform(post("/api/public/bookings").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isNotFound());
	}

	@Test
	void adminWriteWithoutCsrfTokenIs403EvenWhenLoggedIn() throws Exception {
		MockHttpSession session = loggedInSession();

		mvc.perform(delete("/api/admin/session").session(session))
			.andExpect(status().isForbidden())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
		mvc.perform(post("/api/admin/anything").session(session))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
		mvc.perform(get("/api/admin/session").session(session)).andExpect(status().isOk());
	}

	@Test
	void logoutEndsSession_A8() throws Exception {
		MockHttpSession session = loggedInSession();

		mvc.perform(delete("/api/admin/session").session(session).with(csrf()))
			.andExpect(status().isNoContent())
			.andExpect(cookie().maxAge("JSESSIONID", 0))
			.andExpect(cookie().maxAge("remember-me", 0));

		assertThat(session.isInvalid()).isTrue();
		mvc.perform(get("/api/admin/session").session(new MockHttpSession()))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void rememberMeSetsLongLivedCookieThatLogsBackIn_A8() throws Exception {
		MvcResult result = mvc.perform(login(OWNER_PHONE, PASSWORD, true).with(csrf()))
			.andExpect(status().isOk())
			.andExpect(cookie().exists("remember-me"))
			.andExpect(cookie().httpOnly("remember-me", true))
			.andExpect(cookie().secure("remember-me", true))
			.andExpect(cookie().maxAge("remember-me", 30 * 24 * 60 * 60))
			.andReturn();
		Cookie rememberMe = result.getResponse().getCookie("remember-me");

		// A fresh browser session with only the remember-me cookie is logged in.
		mvc.perform(get("/api/admin/session").cookie(rememberMe))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.phone").value(OWNER_PHONE));
	}

	@Test
	void publicPathsNeedNoLogin() throws Exception {
		mvc.perform(get("/api/public/salon")).andExpect(status().isOk());
		// An unknown public path reaches MVC and is a plain 404, not 401/403.
		mvc.perform(get("/api/public/no-such-endpoint"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void pathsOutsideTheApiAreDenied() throws Exception {
		mvc.perform(get("/")).andExpect(status().isUnauthorized());
		mvc.perform(get("/greeting")).andExpect(status().isUnauthorized());
	}

	private MockHttpSession loggedInSession() throws Exception {
		return (MockHttpSession) mvc.perform(login(OWNER_PHONE, PASSWORD, false).with(csrf()))
			.andExpect(status().isOk())
			.andReturn().getRequest().getSession(false);
	}

	private static MockHttpServletRequestBuilder login(String phone, String password, boolean rememberMe) {
		return post("/api/admin/session").contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"phone":"%s","password":"%s","rememberMe":%s}""".formatted(phone, password, rememberMe));
	}

}
