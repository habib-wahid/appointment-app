package com.salon.appointment_api.salon.internal;

import java.time.Duration;

import com.salon.appointment_api.salon.SalonRules;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/**
 * The rule columns of {@code salon}, in whole minutes / days. A class, not a record: Hibernate
 * instantiates record embeddables by component name order, which silently swaps same-typed columns.
 */
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
class RuleSettings {

	@Column(name = "slot_interval_min", nullable = false)
	private int slotIntervalMin;

	@Column(name = "buffer_min", nullable = false)
	private int bufferMin;

	@Column(name = "booking_window_days", nullable = false)
	private int bookingWindowDays;

	@Column(name = "min_notice_min", nullable = false)
	private int minNoticeMin;

	@Column(name = "cancel_cutoff_min", nullable = false)
	private int cancelCutoffMin;

	@Column(name = "max_upcoming_per_phone", nullable = false)
	private int maxUpcomingPerPhone;

	@Column(name = "no_show_grace_min", nullable = false)
	private int noShowGraceMin;

	static RuleSettings from(SalonRules rules) {
		return new RuleSettings(minutes(rules.slotInterval()), minutes(rules.buffer()), rules.bookingWindowDays(),
				minutes(rules.minimumNotice()), minutes(rules.cancelCutoff()), rules.maxUpcomingPerPhone(),
				minutes(rules.noShowGrace()));
	}

	SalonRules toRules() {
		return new SalonRules(Duration.ofMinutes(slotIntervalMin), Duration.ofMinutes(bufferMin), bookingWindowDays,
				Duration.ofMinutes(minNoticeMin), Duration.ofMinutes(cancelCutoffMin), maxUpcomingPerPhone,
				Duration.ofMinutes(noShowGraceMin));
	}

	private static int minutes(Duration duration) {
		return Math.toIntExact(duration.toMinutes());
	}

}
