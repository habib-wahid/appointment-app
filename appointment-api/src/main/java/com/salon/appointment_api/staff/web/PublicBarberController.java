package com.salon.appointment_api.staff.web;

import java.util.List;
import java.util.UUID;

import com.salon.appointment_api.staff.Barbers;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Customer booking page: the barbers to choose from (C2). */
@RestController
class PublicBarberController {

	private final Barbers barbers;

	private final UUID salonId;

	PublicBarberController(Barbers barbers, @Value("${salon.id}") UUID salonId) {
		this.barbers = barbers;
		this.salonId = salonId;
	}

	/** Active barbers in list order (the order "any available" also uses, BR8). */
	@GetMapping("/api/public/barbers")
	List<PublicBarberResponse> list() {
		return barbers.activeInOrder(salonId).stream().map(b -> new PublicBarberResponse(b.id(), b.name())).toList();
	}

}
