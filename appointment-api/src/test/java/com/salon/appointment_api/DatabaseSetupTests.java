package com.salon.appointment_api;

import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Proves the database baseline from backlog 0.1 (ADR 0002): Flyway migrates PostgreSQL, and
 * btree_gist exclusion constraints reject overlapping ranges per barber with SQLSTATE 23P01.
 * Backlog 2.6 relies on this for BR1.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DatabaseSetupTests {

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void flywayAppliedTheBaselineMigration() {
		Integer applied = jdbc.queryForObject(
				"SELECT count(*) FROM flyway_schema_history WHERE version = '1' AND success", Integer.class);

		assertThat(applied).isEqualTo(1);
	}

	@Test
	void btreeGistExtensionIsInstalled_BR1() {
		Integer installed = jdbc.queryForObject(
				"SELECT count(*) FROM pg_extension WHERE extname = 'btree_gist'", Integer.class);

		assertThat(installed).isEqualTo(1);
	}

	/**
	 * Same shape as the BR1 constraint in ADR 0002, on a temporary table that disappears when
	 * the test's transaction rolls back.
	 */
	@Test
	@Transactional
	void exclusionConstraintRejectsOverlappingRangesForTheSameBarber_BR1() {
		jdbc.execute("""
				CREATE TEMPORARY TABLE overlap_probe (
				    barber_id uuid NOT NULL,
				    occupied  tstzrange NOT NULL,
				    status    text NOT NULL,
				    EXCLUDE USING gist (barber_id WITH =, occupied WITH &&)
				        WHERE (status IN ('BOOKED', 'ARRIVED', 'COMPLETED'))
				) ON COMMIT DROP
				""");
		UUID rahim = UUID.randomUUID();
		UUID karim = UUID.randomUUID();

		insert(rahim, "2026-12-19T04:00:00Z", "2026-12-19T04:40:00Z", "BOOKED");
		// Half-open ranges: a booking may start exactly when the previous one ends.
		insert(rahim, "2026-12-19T04:40:00Z", "2026-12-19T05:00:00Z", "BOOKED");
		// Another barber may have the same time.
		insert(karim, "2026-12-19T04:00:00Z", "2026-12-19T04:40:00Z", "BOOKED");
		// Cancelled and no-show rows do not hold the time.
		insert(rahim, "2026-12-19T04:10:00Z", "2026-12-19T04:30:00Z", "CANCELLED");

		jdbc.execute("SAVEPOINT before_overlap");
		assertThatThrownBy(() -> insert(rahim, "2026-12-19T04:30:00Z", "2026-12-19T04:50:00Z", "BOOKED"))
			.isInstanceOf(DataIntegrityViolationException.class)
			.satisfies(ex -> assertThat(sqlState(ex)).isEqualTo("23P01"));
		jdbc.execute("ROLLBACK TO SAVEPOINT before_overlap");

		assertThat(jdbc.queryForObject("SELECT count(*) FROM overlap_probe", Integer.class)).isEqualTo(4);
	}

	private void insert(UUID barberId, String start, String end, String status) {
		jdbc.update("INSERT INTO overlap_probe (barber_id, occupied, status) VALUES (?, tstzrange(?, ?, '[)'), ?)",
				barberId, utc(start), utc(end), status);
	}

	private static OffsetDateTime utc(String instant) {
		return Instant.parse(instant).atOffset(ZoneOffset.UTC);
	}

	private static String sqlState(Throwable ex) {
		for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
			if (cause instanceof SQLException sql && sql.getSQLState() != null) {
				return sql.getSQLState();
			}
		}
		return null;
	}

}
