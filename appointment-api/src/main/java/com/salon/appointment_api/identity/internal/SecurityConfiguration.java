package com.salon.appointment_api.identity.internal;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import jakarta.servlet.DispatcherType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.RememberMeServices;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.rememberme.TokenBasedRememberMeServices;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.DelegatingSecurityContextRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Spring Security setup for ADR 0004: server-side session, cookie-to-header CSRF,
 * optional remember-me, {@code /api/admin/**} authenticated, {@code /api/public/**}
 * open, everything else denied.
 */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@EnableConfigurationProperties({ OwnerAccountProperties.class, SecurityProperties.class })
class SecurityConfiguration {

	private static final Logger log = LoggerFactory.getLogger(SecurityConfiguration.class);

	static final String SESSION_PATH = "/api/admin/session";

	static final String REMEMBER_ME_COOKIE = "remember-me";

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, CookieCsrfTokenRepository csrfTokenRepository,
			SpaCsrfTokenRequestHandler csrfTokenRequestHandler, SecurityContextRepository securityContextRepository,
			RememberMeServices rememberMeServices,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver,
			@Value("${server.servlet.session.cookie.name:JSESSIONID}") String sessionCookieName) {
		ProblemSecurityHandlers problems = new ProblemSecurityHandlers(handlerExceptionResolver);
		return http
			.authorizeHttpRequests(auth -> auth
				.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
				.requestMatchers(HttpMethod.POST, SESSION_PATH).permitAll()
				.requestMatchers("/api/public/**").permitAll()
				.requestMatchers("/api/admin/**").authenticated()
				.anyRequest().denyAll())
			.csrf(csrf -> csrf
				// Public endpoints carry no session, so CSRF does not apply. The login POST is exempt
				// so the very first request works without a token (login CSRF is harmless with a
				// single owner account); the token is rotated on login and required on every other write.
				.ignoringRequestMatchers(PathPatternRequestMatcher.withDefaults().matcher("/api/public/**"),
						PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, SESSION_PATH))
				.csrfTokenRepository(csrfTokenRepository)
				.csrfTokenRequestHandler(csrfTokenRequestHandler))
			.securityContext(context -> context.securityContextRepository(securityContextRepository))
			.rememberMe(rememberMe -> rememberMe.rememberMeServices(rememberMeServices))
			.logout(logout -> logout
				.logoutRequestMatcher(PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.DELETE, SESSION_PATH))
				.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
				.deleteCookies(sessionCookieName))
			.exceptionHandling(exceptions -> exceptions
				.authenticationEntryPoint(problems)
				.accessDeniedHandler(problems))
			.requestCache(AbstractHttpConfigurer::disable)
			.formLogin(AbstractHttpConfigurer::disable)
			.httpBasic(AbstractHttpConfigurer::disable)
			.build();
	}

	@Bean
	CookieCsrfTokenRepository csrfTokenRepository() {
		CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
		repository.setCookieCustomizer(cookie -> cookie.secure(true).sameSite("Lax"));
		return repository;
	}

	@Bean
	SpaCsrfTokenRequestHandler csrfTokenRequestHandler() {
		return new SpaCsrfTokenRequestHandler();
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new DelegatingSecurityContextRepository(new RequestAttributeSecurityContextRepository(),
				new HttpSessionSecurityContextRepository());
	}

	/** Session fixation protection plus CSRF token rotation, applied by the login endpoint. */
	@Bean
	SessionAuthenticationStrategy sessionAuthenticationStrategy(CookieCsrfTokenRepository csrfTokenRepository,
			SpaCsrfTokenRequestHandler csrfTokenRequestHandler) {
		CsrfAuthenticationStrategy csrf = new CsrfAuthenticationStrategy(csrfTokenRepository);
		csrf.setRequestHandler(csrfTokenRequestHandler);
		return new CompositeSessionAuthenticationStrategy(List.of(new ChangeSessionIdAuthenticationStrategy(), csrf));
	}

	@Bean
	ConfiguredOwnerDetailsService ownerDetailsService(OwnerAccountProperties owner) {
		return new ConfiguredOwnerDetailsService(owner);
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	AuthenticationManager authenticationManager(ConfiguredOwnerDetailsService ownerDetailsService,
			PasswordEncoder passwordEncoder) {
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(ownerDetailsService);
		provider.setPasswordEncoder(passwordEncoder);
		return new ProviderManager(provider);
	}

	/** "Keep me logged in". The login endpoint calls it only when {@code rememberMe} is true. */
	@Bean
	TokenBasedRememberMeServices rememberMeServices(SecurityProperties properties,
			ConfiguredOwnerDetailsService ownerDetailsService) {
		String key = properties.rememberMeKey();
		if (key == null || key.isBlank()) {
			log.warn("SALON_SECURITY_REMEMBER_ME_KEY is not set; using a random key. "
					+ "\"Keep me logged in\" will not survive a restart.");
			key = UUID.randomUUID().toString();
		}
		TokenBasedRememberMeServices services = new TokenBasedRememberMeServices(key, ownerDetailsService,
				TokenBasedRememberMeServices.RememberMeTokenAlgorithm.SHA256);
		services.setCookieName(REMEMBER_ME_COOKIE);
		services.setAlwaysRemember(true);
		services.setUseSecureCookie(true);
		services.setCookieCustomizer(cookie -> cookie.setAttribute("SameSite", "Lax"));
		services.setTokenValiditySeconds((int) properties.rememberMeValidity().toSeconds());
		return services;
	}

	@Bean
	LoginAttemptLimiter loginAttemptLimiter(SecurityProperties properties) {
		return new LoginAttemptLimiter(properties, Clock.systemUTC());
	}

}
