package com.salon.appointment_api.catalog.internal;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.salon.appointment_api.catalog.LocalizedName;
import com.salon.appointment_api.catalog.ServiceDetails;
import com.salon.appointment_api.catalog.Services;
import com.salon.appointment_api.shared.ApiException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The catalog's application service: the public {@link Services} API for other modules and
 * the owner's edits (A1) for the admin controller. Everything is scoped to the current salon
 * ({@code salon.id}); a service of another salon is "not found".
 */
@Component
@Transactional(readOnly = true)
public class Catalog implements Services {

	private final ServiceRepository repository;

	private final UUID salonId;

	Catalog(ServiceRepository repository, @Value("${salon.id}") UUID salonId) {
		this.repository = repository;
		this.salonId = salonId;
	}

	@Override
	public Optional<ServiceDetails> find(UUID serviceId) {
		return repository.findByIdAndSalonId(serviceId, salonId).map(Service::toDetails);
	}

	@Override
	public List<ServiceDetails> activeServices() {
		return repository.findBySalonIdAndActiveTrueOrderByDisplayOrderAscNameEnAsc(salonId).stream()
			.map(Service::toDetails)
			.toList();
	}

	/** All services, inactive included, in display order (A1). */
	public List<ServiceDetails> allServices() {
		return repository.findBySalonIdOrderByDisplayOrderAscNameEnAsc(salonId).stream()
			.map(Service::toDetails)
			.toList();
	}

	/** @throws ApiException 404 {@code NOT_FOUND} */
	public ServiceDetails get(UUID serviceId) {
		return find(serviceId).orElseThrow(() -> notFound(serviceId));
	}

	/** Adds a service at the end of the list (A1). */
	@Transactional
	public ServiceDetails create(LocalizedName name, BigDecimal price, int durationMin, boolean active) {
		int order = repository.maxDisplayOrder(salonId) + 1;
		return repository.save(Service.create(salonId, name, price, durationMin, active, order)).toDetails();
	}

	/** Edits or (de)activates a service (A1). @throws ApiException 404 {@code NOT_FOUND} */
	@Transactional
	public ServiceDetails update(UUID serviceId, LocalizedName name, BigDecimal price, int durationMin,
			boolean active) {
		Service service = repository.findByIdAndSalonId(serviceId, salonId).orElseThrow(() -> notFound(serviceId));
		service.change(name, price, durationMin, active);
		return service.toDetails();
	}

	private static ApiException notFound(UUID serviceId) {
		return ApiException.notFound("Service " + serviceId + " was not found.");
	}

}
