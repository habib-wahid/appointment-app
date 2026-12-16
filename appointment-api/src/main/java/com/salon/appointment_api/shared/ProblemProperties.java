package com.salon.appointment_api.shared;

/**
 * Names of the extra properties the API adds to a {@code ProblemDetail}.
 * See "Conventions" in docs/architecture/api.md.
 */
public final class ProblemProperties {

	/** Business rule ID for rule violations, e.g. {@code "BR10"}. */
	public static final String RULE = "rule";

	/** Machine-readable code for errors that are not rule violations, e.g. {@code "VALIDATION_FAILED"}. */
	public static final String CODE = "code";

	/** Field errors on a 400 validation problem: a list of {@code {field, message}}. */
	public static final String ERRORS = "errors";

	private ProblemProperties() {
	}

}
