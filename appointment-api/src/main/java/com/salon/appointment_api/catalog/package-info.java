/**
 * Service catalog (A1, C1): what the salon sells, with price and duration. Public API:
 * {@link com.salon.appointment_api.catalog.Services}. Depends on no business module.
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Catalog",
		allowedDependencies = { "shared" }
)
package com.salon.appointment_api.catalog;
