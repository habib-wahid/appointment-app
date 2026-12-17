package com.salon.appointment_api.salon;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.salon.appointment_api.TestcontainersConfiguration;
import com.salon.appointment_api.salon.internal.SalonService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The salon seeded by {@code V2__salon.sql} and the settings round trip through PostgreSQL
 * (A3, BR3–BR7, BR10, BR11). Bootstraps the salon module alone, which proves it needs no other
 * business module. Tests that change settings roll back.
 */
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class SalonsIntegrationTests {

	static final UUID SALON_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	@Autowired
	Salons salons;

	@Autowired
	SalonService salonService;

	@Autowired
	EntityManager entityManager;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void seedsOneSalonInDhaka_A3() {
		SalonSettings salon = salons.current();

		assertThat(salon.salonId()).isEqualTo(SALON_ID);
		assertThat(salon.name()).isEqualTo("[SALON NAME]");
		assertThat(salon.zone()).isEqualTo(ZoneId.of("Asia/Dhaka"));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM salon", Integer.class)).isEqualTo(1);
	}

	@Test
	void seedsRuleDefaultsFromTheRequirements_BR3_BR4_BR5_BR6_BR7_BR10_BR11() {
		SalonRules rules = salons.current().rules();

		assertThat(rules.slotInterval()).isEqualTo(Duration.ofMinutes(30));
		assertThat(rules.buffer()).isEqualTo(Duration.ofMinutes(5));
		assertThat(rules.bookingWindowDays()).isEqualTo(7);
		assertThat(rules.minimumNotice()).isEqualTo(Duration.ofMinutes(30));
		assertThat(rules.cancelCutoff()).isEqualTo(Duration.ofHours(1));
		assertThat(rules.maxUpcomingPerPhone()).isEqualTo(2);
		assertThat(rules.noShowGrace()).isEqualTo(Duration.ofMinutes(15));
	}

	@Test
	void seedsOpeningHoursFromTheDesign_TenToNineClosedFriday_A3() {
		SalonSettings salon = salons.current();

		assertThat(salon.hoursOn(DayOfWeek.FRIDAY)).isEmpty();
		for (DayOfWeek day : List.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
				DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY)) {
			assertThat(salon.hoursOn(day)).contains(new OpeningHours(day, LocalTime.of(10, 0), LocalTime.of(21, 0)));
		}
		assertThat(salon.holidays()).isEmpty();
	}

	@Test
	@Transactional
	void updatedSettingsArePersisted_A3() {
		LocalDate eid = LocalDate.of(2027, 3, 20);
		SalonRules rules = new SalonRules(Duration.ofMinutes(15), Duration.ofMinutes(10), 14, Duration.ofMinutes(60),
				Duration.ofMinutes(120), 3, Duration.ofMinutes(20));
		List<OpeningHours> hours = List.of(
				new OpeningHours(DayOfWeek.SATURDAY, LocalTime.of(9, 0), LocalTime.of(20, 0)),
				new OpeningHours(DayOfWeek.SUNDAY, LocalTime.of(9, 0), LocalTime.of(20, 0)));

		salonService.updateSettings(hours, Set.of(eid), rules);
		entityManager.flush();
		entityManager.clear();

		SalonSettings reloaded = salons.current();
		assertThat(reloaded.rules()).isEqualTo(rules);
		assertThat(reloaded.openingHours()).containsExactlyElementsOf(hours);
		assertThat(reloaded.hoursOn(DayOfWeek.MONDAY)).isEmpty();
		assertThat(reloaded.holidays()).containsExactly(eid);
		assertThat(reloaded.isHoliday(eid)).isTrue();
		assertThat(jdbc.queryForObject("SELECT slot_interval_min FROM salon WHERE id = ?", Integer.class, SALON_ID))
			.isEqualTo(15);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM salon_opening_hours WHERE salon_id = ?", Integer.class,
				SALON_ID))
			.isEqualTo(2);
		// Wall-clock times are stored as is, not shifted by hibernate.jdbc.time_zone (UTC).
		assertThat(jdbc.queryForObject(
				"SELECT opens_at::text FROM salon_opening_hours WHERE salon_id = ? AND day_of_week = 'SATURDAY'",
				String.class, SALON_ID))
			.isEqualTo("09:00:00");
	}

}
