package com.salon.appointment_api.staff.web;

import java.util.List;
import java.util.UUID;

import com.salon.appointment_api.staff.internal.BarberManagement;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Owner: barbers, weekly hours, off day and leave (A2). Secured by identity (session + CSRF). */
@RestController
@RequestMapping("/api/admin/barbers")
class AdminBarberController {

	private final BarberManagement management;

	private final UUID salonId;

	AdminBarberController(BarberManagement management, @Value("${salon.id}") UUID salonId) {
		this.management = management;
		this.salonId = salonId;
	}

	@GetMapping
	List<BarberScheduleResponse> list() {
		return management.all(salonId).stream().map(BarberScheduleResponse::of).toList();
	}

	@GetMapping("/{id}")
	BarberScheduleResponse get(@PathVariable UUID id) {
		return BarberScheduleResponse.of(management.get(salonId, id));
	}

	@PutMapping("/{id}")
	BarberScheduleResponse update(@PathVariable UUID id, @Valid @RequestBody BarberScheduleRequest request) {
		return BarberScheduleResponse.of(management.update(salonId, id, request.toChange()));
	}

}
