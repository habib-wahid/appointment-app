package com.salon.appointment_api.salon.web;

import com.salon.appointment_api.salon.Salons;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public salon profile for the customer pages (A3). No login. */
@RestController
class SalonController {

	private final Salons salons;

	SalonController(Salons salons) {
		this.salons = salons;
	}

	@GetMapping("/api/public/salon")
	SalonResponse salon() {
		return SalonResponse.from(salons.current());
	}

}
