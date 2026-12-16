package com.salon.appointment_api.shared;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.HttpStatus;

/**
 * Thrown for API errors that are not business-rule violations, such as a missing
 * resource or a failed login. Rendered as a {@code ProblemDetail} with
 * {@code "code": "<CODE>"} and the given status.
 */
public class ApiException extends RuntimeException {

	private final HttpStatus status;

	private final String code;

	private final Map<String, Object> properties;

	public ApiException(HttpStatus status, String code, String detail) {
		this(status, code, detail, Map.of());
	}

	private ApiException(HttpStatus status, String code, String detail, Map<String, Object> properties) {
		super(detail);
		this.status = Objects.requireNonNull(status, "status");
		this.code = Objects.requireNonNull(code, "code");
		this.properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties));
	}

	/** 404 with code {@code NOT_FOUND}. */
	public static ApiException notFound(String detail) {
		return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", detail);
	}

	/** Returns a copy with an extra {@code ProblemDetail} property. */
	public ApiException with(String name, Object value) {
		if (ProblemProperties.RULE.equals(name) || ProblemProperties.CODE.equals(name)) {
			throw new IllegalArgumentException("'" + name + "' is reserved");
		}
		Map<String, Object> copy = new LinkedHashMap<>(properties);
		copy.put(Objects.requireNonNull(name, "name"), value);
		return new ApiException(status, code, getMessage(), copy);
	}

	public HttpStatus status() {
		return status;
	}

	public String code() {
		return code;
	}

	public Map<String, Object> properties() {
		return properties;
	}

}
