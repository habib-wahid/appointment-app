package com.salon.appointment_api.salon.internal;

import java.time.LocalDate;
import java.util.Collection;
import java.util.UUID;

import com.salon.appointment_api.salon.OpeningHours;
import com.salon.appointment_api.salon.SalonRules;
import com.salon.appointment_api.salon.SalonSettings;
import com.salon.appointment_api.salon.Salons;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implements {@link Salons} for other modules, plus the owner's settings update (A3), which only
 * this module's web layer calls.
 */
@Service
@Transactional(readOnly = true)
public class SalonService implements Salons {

	private final SalonRepository salons;

	private final UUID salonId;

	SalonService(SalonRepository salons, @Value("${salon.id}") UUID salonId) {
		this.salons = salons;
		this.salonId = salonId;
	}

	@Override
	public SalonSettings current() {
		return load().toSettings();
	}

	/**
	 * Replaces the current salon's opening hours, holidays and rule values. Callers validate the
	 * owner's input first; the domain types reject anything inconsistent.
	 */
	@Transactional
	public SalonSettings updateSettings(Collection<OpeningHours> openingHours, Collection<LocalDate> holidays,
			SalonRules rules) {
		Salon salon = load();
		salon.changeSettings(openingHours, holidays, rules);
		return salon.toSettings();
	}

	private Salon load() {
		return salons.findById(salonId)
			.orElseThrow(() -> new IllegalStateException("No salon with id " + salonId + " (salon.id)"));
	}

}
