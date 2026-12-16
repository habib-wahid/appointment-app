package com.salon.appointment_api.identity.web;

import java.time.Duration;

import com.salon.appointment_api.identity.internal.LoginAttemptLimiter;
import com.salon.appointment_api.shared.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.authentication.RememberMeServices;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Owner login (A8, ADR 0004). {@code DELETE /api/admin/session} (logout) is handled by
 * Spring Security's logout filter, see {@code SecurityConfiguration}.
 */
@RestController
@RequestMapping("/api/admin/session")
class SessionController {

	private final AuthenticationManager authenticationManager;

	private final SessionAuthenticationStrategy sessionAuthenticationStrategy;

	private final SecurityContextRepository securityContextRepository;

	private final RememberMeServices rememberMeServices;

	private final LoginAttemptLimiter loginAttemptLimiter;

	private final SecurityContextHolderStrategy contextHolder = SecurityContextHolder.getContextHolderStrategy();

	SessionController(AuthenticationManager authenticationManager,
			SessionAuthenticationStrategy sessionAuthenticationStrategy,
			SecurityContextRepository securityContextRepository, RememberMeServices rememberMeServices,
			LoginAttemptLimiter loginAttemptLimiter) {
		this.authenticationManager = authenticationManager;
		this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
		this.securityContextRepository = securityContextRepository;
		this.rememberMeServices = rememberMeServices;
		this.loginAttemptLimiter = loginAttemptLimiter;
	}

	@PostMapping
	OwnerSessionResponse login(@Valid @RequestBody LoginRequest login, HttpServletRequest request,
			HttpServletResponse response) {
		String ip = request.getRemoteAddr();
		loginAttemptLimiter.retryAfter(login.phone(), ip).ifPresent(wait -> {
			throw tooManyAttempts(wait, response);
		});

		Authentication authentication;
		try {
			authentication = authenticationManager
				.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(login.phone(), login.password()));
		}
		catch (AuthenticationException ex) {
			loginAttemptLimiter.recordFailure(login.phone(), ip);
			// Same answer for an unknown phone and a wrong password.
			throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS",
					"The mobile number or password is wrong.");
		}
		loginAttemptLimiter.recordSuccess(login.phone());

		sessionAuthenticationStrategy.onAuthentication(authentication, request, response);
		SecurityContext context = contextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		contextHolder.setContext(context);
		securityContextRepository.saveContext(context, request, response);
		if (login.keepLoggedIn()) {
			rememberMeServices.loginSuccess(request, response, authentication);
		}
		return new OwnerSessionResponse(authentication.getName());
	}

	@GetMapping
	OwnerSessionResponse current(Authentication authentication) {
		return new OwnerSessionResponse(authentication.getName());
	}

	private static ApiException tooManyAttempts(Duration wait, HttpServletResponse response) {
		long seconds = Math.max(1, (wait.toMillis() + 999) / 1000);
		response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(seconds));
		return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS",
				"Too many failed logins. Try again later.")
			.with("retryAfterSeconds", seconds);
	}

}
