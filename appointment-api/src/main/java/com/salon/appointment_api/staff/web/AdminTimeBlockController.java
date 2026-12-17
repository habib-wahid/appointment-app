package com.salon.appointment_api.staff.web;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.salon.appointment_api.staff.internal.TimeBlockManagement;
import jakarta.validation.Valid;
import org.jspecify.annotations.Nullable;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Owner: block a barber's time (A7). Secured by identity (session + CSRF). */
@RestController
@RequestMapping("/api/admin/blocks")
class AdminTimeBlockController {

	private final TimeBlockManagement management;

	private final UUID salonId;

	AdminTimeBlockController(TimeBlockManagement management, @Value("${salon.id}") UUID salonId) {
		this.management = management;
		this.salonId = salonId;
	}

	@PostMapping
	ResponseEntity<TimeBlockResponse> create(@Valid @RequestBody TimeBlockRequest request) {
		TimeBlockResponse created = TimeBlockResponse.of(management.create(salonId, request.toNewTimeBlock()));
		return ResponseEntity.created(URI.create("/api/admin/blocks/" + created.id())).body(created);
	}

	@GetMapping
	List<TimeBlockResponse> onDate(@RequestParam LocalDate date, @RequestParam(required = false) @Nullable UUID barberId) {
		return management.onDate(salonId, date, barberId).stream().map(TimeBlockResponse::of).toList();
	}

	@DeleteMapping("/{id}")
	ResponseEntity<Void> delete(@PathVariable UUID id) {
		management.delete(salonId, id);
		return ResponseEntity.noContent().build();
	}

}
