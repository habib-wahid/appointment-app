package com.salon.appointment_api.identity.web;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Optional;

import com.salon.appointment_api.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the real server to check the cookie attributes from ADR 0004 and the
 * cookie-to-header CSRF flow the web app uses.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
		"salon.owner.phone=" + SessionControllerTests.OWNER_PHONE,
		"salon.owner.password-hash=" + SessionControllerTests.TEST_ONLY_HASH,
		"salon.security.remember-me-key=test-only-remember-me-key" })
@Import(TestcontainersConfiguration.class)
class SessionCookieIntegrationTests {

	@LocalServerPort
	int port;

	HttpClient http = HttpClient.newHttpClient();

	@Test
	void loginFlowSetsHttpOnlySecureSameSiteLaxSessionCookie_A8() throws Exception {
		// 1. Any first request hands out the CSRF token cookie (readable by JS).
		HttpResponse<String> first = send(HttpRequest.newBuilder(uri("/api/admin/session")).GET());
		assertThat(first.statusCode()).isEqualTo(401);
		String xsrf = cookieValue(first, "XSRF-TOKEN").orElseThrow();
		assertThat(setCookie(first, "XSRF-TOKEN").orElseThrow()).doesNotContainIgnoringCase("HttpOnly");

		// 2. Log in, echoing the token in the X-XSRF-TOKEN header.
		HttpResponse<String> login = send(HttpRequest.newBuilder(uri("/api/admin/session"))
			.header("Content-Type", "application/json")
			.header("Cookie", "XSRF-TOKEN=" + xsrf)
			.header("X-XSRF-TOKEN", xsrf)
			.POST(HttpRequest.BodyPublishers.ofString("""
					{"phone":"%s","password":"%s","rememberMe":false}"""
				.formatted(SessionControllerTests.OWNER_PHONE, SessionControllerTests.PASSWORD))));
		assertThat(login.statusCode()).isEqualTo(200);

		String sessionCookie = setCookie(login, "JSESSIONID").orElseThrow();
		assertThat(sessionCookie).containsIgnoringCase("HttpOnly")
			.containsIgnoringCase("Secure")
			.containsIgnoringCase("SameSite=Lax")
			.doesNotContainIgnoringCase("Max-Age")
			.doesNotContainIgnoringCase("Expires");
		assertThat(setCookie(login, "remember-me")).isEmpty();

		// 3. The token is rotated on login; the new one is sent back right away.
		String newXsrf = cookieValue(login, "XSRF-TOKEN").orElseThrow();
		assertThat(newXsrf).isNotEqualTo(xsrf);

		String session = cookieValue(login, "JSESSIONID").orElseThrow();
		HttpResponse<String> me = send(HttpRequest.newBuilder(uri("/api/admin/session"))
			.header("Cookie", "JSESSIONID=" + session)
			.GET());
		assertThat(me.statusCode()).isEqualTo(200);
		assertThat(me.body()).contains(SessionControllerTests.OWNER_PHONE);

		// 4. Log out with the rotated token.
		HttpResponse<String> logout = send(HttpRequest.newBuilder(uri("/api/admin/session"))
			.header("Cookie", "JSESSIONID=" + session + "; XSRF-TOKEN=" + newXsrf)
			.header("X-XSRF-TOKEN", newXsrf)
			.DELETE());
		assertThat(logout.statusCode()).isEqualTo(204);

		HttpResponse<String> after = send(HttpRequest.newBuilder(uri("/api/admin/session"))
			.header("Cookie", "JSESSIONID=" + session)
			.GET());
		assertThat(after.statusCode()).isEqualTo(401);
	}

	@Test
	void rememberMeCookieIsHttpOnlySecureSameSiteLax_A8() throws Exception {
		String xsrf = cookieValue(send(HttpRequest.newBuilder(uri("/api/admin/session")).GET()), "XSRF-TOKEN")
			.orElseThrow();

		HttpResponse<String> login = send(HttpRequest.newBuilder(uri("/api/admin/session"))
			.header("Content-Type", "application/json")
			.header("Cookie", "XSRF-TOKEN=" + xsrf)
			.header("X-XSRF-TOKEN", xsrf)
			.POST(HttpRequest.BodyPublishers.ofString("""
					{"phone":"%s","password":"%s","rememberMe":true}"""
				.formatted(SessionControllerTests.OWNER_PHONE, SessionControllerTests.PASSWORD))));

		assertThat(login.statusCode()).isEqualTo(200);
		assertThat(setCookie(login, "remember-me").orElseThrow()).containsIgnoringCase("HttpOnly")
			.containsIgnoringCase("Secure")
			.containsIgnoringCase("SameSite=Lax")
			.containsIgnoringCase("Max-Age=2592000");
	}

	private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
		return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + port + path);
	}

	/** The last Set-Cookie for this name that is not a deletion. */
	private static Optional<String> setCookie(HttpResponse<?> response, String name) {
		List<String> matches = response.headers().allValues("Set-Cookie").stream()
			.filter(c -> c.startsWith(name + "="))
			.filter(c -> !c.startsWith(name + "=;"))
			.toList();
		return matches.isEmpty() ? Optional.empty() : Optional.of(matches.getLast());
	}

	private static Optional<String> cookieValue(HttpResponse<?> response, String name) {
		return setCookie(response, name).map(c -> c.substring(name.length() + 1, c.indexOf(';') > 0 ? c.indexOf(';') : c.length()));
	}

}
