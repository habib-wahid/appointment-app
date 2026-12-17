package com.salon.appointment_api.catalog.web;

import java.util.List;

import com.salon.appointment_api.catalog.Services;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The customer's service list (C1): active services only, in display order. */
@RestController
class PublicServiceController {

	private final Services services;

	PublicServiceController(Services services) {
		this.services = services;
	}

	@GetMapping("/api/public/services")
	List<ServiceResponse> list() {
		return services.activeServices().stream().map(ServiceResponse::of).toList();
	}

}
