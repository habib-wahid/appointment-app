package com.salon.appointment_api.catalog.web;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.salon.appointment_api.catalog.internal.Catalog;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Owner's service management (A1). There is no delete: the owner disables a service with
 * {@code active: false}, so past appointments keep their service.
 */
@RestController
@RequestMapping("/api/admin/services")
class AdminServiceController {

	private final Catalog catalog;

	AdminServiceController(Catalog catalog) {
		this.catalog = catalog;
	}

	@GetMapping
	List<AdminServiceResponse> list() {
		return catalog.allServices().stream().map(AdminServiceResponse::of).toList();
	}

	@GetMapping("/{id}")
	AdminServiceResponse get(@PathVariable UUID id) {
		return AdminServiceResponse.of(catalog.get(id));
	}

	@PostMapping
	ResponseEntity<AdminServiceResponse> create(@Valid @RequestBody ServiceInput input) {
		AdminServiceResponse created = AdminServiceResponse
			.of(catalog.create(input.name(), input.price(), input.durationMin(), input.active()));
		return ResponseEntity.created(URI.create("/api/admin/services/" + created.id())).body(created);
	}

	@PutMapping("/{id}")
	AdminServiceResponse update(@PathVariable UUID id, @Valid @RequestBody ServiceInput input) {
		return AdminServiceResponse
			.of(catalog.update(id, input.name(), input.price(), input.durationMin(), input.active()));
	}

}
