package com.salon.appointment_api.catalog;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

import com.salon.appointment_api.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

/** The catalog's public module API, which booking and scheduling use (A1, C1). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ServicesTests {

	static final UUID SALON_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	/** Seeded "Haircut + beard" (V3). */
	static final UUID HAIRCUT_AND_BEARD = UUID.fromString("00000000-0000-0000-0001-000000000003");

	@Autowired
	Services services;

	@Test
	void findsSeededServiceWithDurationAndPrice_C1() {
		ServiceDetails service = services.find(HAIRCUT_AND_BEARD).orElseThrow();

		assertThat(service.id()).isEqualTo(HAIRCUT_AND_BEARD);
		assertThat(service.salonId()).isEqualTo(SALON_ID);
		assertThat(service.name()).isEqualTo(new LocalizedName("চুল কাটা + দাড়ি", "Haircut + beard"));
		assertThat(service.duration()).isEqualTo(Duration.ofMinutes(45));
		assertThat(service.price()).isEqualByComparingTo(new BigDecimal("400.00"));
		assertThat(service.price().scale()).isEqualTo(2);
		assertThat(service.active()).isTrue();
	}

	@Test
	void findReturnsEmptyForUnknownService() {
		assertThat(services.find(UUID.randomUUID())).isEmpty();
	}

	@Test
	void activeServicesStartWithTheSeededOnesInDisplayOrder_C1() {
		assertThat(services.activeServices()).extracting(s -> s.name().en())
			.startsWith("Haircut", "Beard trim", "Haircut + beard", "Clean shave", "Facial");
		assertThat(services.activeServices()).allMatch(ServiceDetails::active);
	}

}
