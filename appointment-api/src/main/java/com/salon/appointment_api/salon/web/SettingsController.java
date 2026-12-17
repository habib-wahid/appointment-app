package com.salon.appointment_api.salon.web;

import java.time.LocalDate;
import java.util.List;

import com.salon.appointment_api.salon.OpeningHours;
import com.salon.appointment_api.salon.internal.SalonService;
import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The owner's salon settings (A3, BR3–BR7, BR10, BR11). Behind the owner login. */
@RestController
@RequestMapping("/api/admin/settings")
class SettingsController {

	private final SalonService salonService;

	SettingsController(SalonService salonService) {
		this.salonService = salonService;
	}

	@GetMapping
	SalonSettingsDto settings() {
		return SalonSettingsDto.from(salonService.current());
	}

	@PutMapping
	SalonSettingsDto update(@Valid @RequestBody SalonSettingsDto input) {
		SettingsInputCheck.check(input);
		List<OpeningHours> openingHours = input.openingHours().stream()
			.flatMap(day -> day.toOpeningHours().stream())
			.toList();
		List<LocalDate> holidays = input.holidays();
		return SalonSettingsDto.from(salonService.updateSettings(openingHours, holidays, input.toRules()));
	}

}
