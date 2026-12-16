package com.salon.appointment_api.identity.internal;

import com.salon.appointment_api.shared.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Renders security failures from the filter chain (401, 403) through the shared
 * {@code ApiExceptionHandler}, so they are {@code ProblemDetail}s like every other error.
 */
class ProblemSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

	private final HandlerExceptionResolver resolver;

	ProblemSecurityHandlers(HandlerExceptionResolver resolver) {
		this.resolver = resolver;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) {
		resolver.resolveException(request, response, null,
				new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Log in to continue."));
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException accessDeniedException) {
		ApiException problem = (accessDeniedException instanceof CsrfException)
				? new ApiException(HttpStatus.FORBIDDEN, "CSRF_TOKEN_INVALID",
						"Missing or invalid CSRF token. Send the XSRF-TOKEN cookie value in the X-XSRF-TOKEN header.")
				: new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You are not allowed to do this.");
		resolver.resolveException(request, response, null, problem);
	}

}
