/**
 * Cross-cutting building blocks every module may use: the API error model
 * (RFC 9457 {@code ProblemDetail} with {@code rule} or {@code code}).
 * Holds no business logic and depends on no other module.
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Shared",
		type = org.springframework.modulith.ApplicationModule.Type.OPEN
)
package com.salon.appointment_api.shared;
