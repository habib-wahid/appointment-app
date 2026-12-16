package com.salon.appointment_api.identity.internal;

import java.util.function.Supplier;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.Nullable;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.util.StringUtils;

/**
 * Cookie-to-header CSRF for the web app: accepts the raw {@code XSRF-TOKEN} cookie
 * value in the {@code X-XSRF-TOKEN} header, and loads the token on every request so
 * the cookie is always present before the first write. Same as Spring Security's
 * {@code csrf().spa()}, but as our own instance so the login endpoint can rotate the
 * token with the same handler.
 */
final class SpaCsrfTokenRequestHandler implements CsrfTokenRequestHandler {

	private final CsrfTokenRequestHandler plain = new CsrfTokenRequestAttributeHandler();

	private final CsrfTokenRequestHandler xor = new XorCsrfTokenRequestAttributeHandler();

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response, Supplier<CsrfToken> csrfToken) {
		xor.handle(request, response, csrfToken);
		// Load the deferred token so CookieCsrfTokenRepository writes the XSRF-TOKEN cookie.
		csrfToken.get();
	}

	@Override
	public @Nullable String resolveCsrfTokenValue(HttpServletRequest request, CsrfToken csrfToken) {
		String header = request.getHeader(csrfToken.getHeaderName());
		return (StringUtils.hasText(header) ? plain : xor).resolveCsrfTokenValue(request, csrfToken);
	}

}
