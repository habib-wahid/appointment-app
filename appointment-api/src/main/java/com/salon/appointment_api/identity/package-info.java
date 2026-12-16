/**
 * Owner login and securing {@code /api/admin/**} (A8, ADR 0004). Depends on no
 * business module; uses only the open {@code shared} module for errors.
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Identity",
		allowedDependencies = { "shared" }
)
package com.salon.appointment_api.identity;
