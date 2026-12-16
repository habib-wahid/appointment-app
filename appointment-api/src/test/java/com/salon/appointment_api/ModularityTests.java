package com.salon.appointment_api;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Fails the build when a module reaches into another module's internals or breaks
 * the allowed dependencies. See docs/architecture/modules.md.
 */
class ModularityTests {

	static final ApplicationModules modules = ApplicationModules.of(AppointmentApiApplication.class);

	@Test
	void verifiesModuleBoundaries() {
		modules.verify();
	}

	@Test
	void writesModuleDocumentation() {
		new Documenter(modules).writeDocumentation();
	}

}
