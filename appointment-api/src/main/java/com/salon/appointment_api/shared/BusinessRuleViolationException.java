package com.salon.appointment_api.shared;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a request breaks a business rule (BR1–BR11). Rendered as a
 * {@code ProblemDetail} with {@code "rule": "<id>"} and any extra properties the
 * screen needs to show (e.g. {@code alternatives} for BR1, {@code upcomingBookings}
 * for BR10). The thrower picks 409 ({@link #conflict}) or 422 ({@link #unprocessable}).
 */
public class BusinessRuleViolationException extends RuntimeException {

	private final String rule;

	private final HttpStatus status;

	private final Map<String, Object> properties;

	private BusinessRuleViolationException(String rule, HttpStatus status, String detail,
			Map<String, Object> properties) {
		super(detail);
		this.rule = Objects.requireNonNull(rule, "rule");
		this.status = status;
		this.properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties));
	}

	/** 409 Conflict: the request clashes with the current state (e.g. BR1 slot taken, BR10 limit). */
	public static BusinessRuleViolationException conflict(String rule, String detail) {
		return new BusinessRuleViolationException(rule, HttpStatus.CONFLICT, detail, Map.of());
	}

	/** 422 Unprocessable Content: the request is well-formed but not allowed (e.g. BR6, BR7). */
	public static BusinessRuleViolationException unprocessable(String rule, String detail) {
		return new BusinessRuleViolationException(rule, HttpStatus.UNPROCESSABLE_CONTENT, detail, Map.of());
	}

	/** Returns a copy with an extra {@code ProblemDetail} property. */
	public BusinessRuleViolationException with(String name, Object value) {
		if (ProblemProperties.RULE.equals(name) || ProblemProperties.CODE.equals(name)) {
			throw new IllegalArgumentException("'" + name + "' is reserved");
		}
		Map<String, Object> copy = new LinkedHashMap<>(properties);
		copy.put(Objects.requireNonNull(name, "name"), value);
		return new BusinessRuleViolationException(rule, status, getMessage(), copy);
	}

	public String rule() {
		return rule;
	}

	public HttpStatus status() {
		return status;
	}

	public Map<String, Object> properties() {
		return properties;
	}

}
