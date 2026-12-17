package com.salon.appointment_api.scheduling.web;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.salon.appointment_api.catalog.ServiceDetails;
import com.salon.appointment_api.catalog.Services;
import com.salon.appointment_api.scheduling.Availability;
import com.salon.appointment_api.scheduling.BookingActor;
import com.salon.appointment_api.shared.ApiException;
import org.jspecify.annotations.Nullable;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customer "Barber and time" screen (C2, C3): the days of the booking window and the free start
 * times of one day, for one barber or "any available" ({@code barberId} absent, BR8).
 */
@RestController
class PublicAvailabilityController {

	private final Availability availability;

	private final Services services;

	PublicAvailabilityController(Availability availability, Services services) {
		this.availability = availability;
		this.services = services;
	}

	@GetMapping("/api/public/availability")
	AvailabilityResponse freeStartTimes(@RequestParam UUID serviceId, @RequestParam(required = false) @Nullable UUID barberId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
		Duration duration = activeService(serviceId).duration();
		List<AvailabilityResponse.Slot> slots = availability
			.freeSlots(barberId, duration, date, BookingActor.CUSTOMER)
			.stream()
			.map(slot -> new AvailabilityResponse.Slot(slot.start().toInstant()))
			.toList();
		return new AvailabilityResponse(date, slots);
	}

	@GetMapping("/api/public/availability/days")
	AvailabilityDaysResponse days(@RequestParam UUID serviceId,
			@RequestParam(required = false) @Nullable UUID barberId) {
		activeService(serviceId);
		return new AvailabilityDaysResponse(availability.days(barberId).stream()
			.map(d -> new AvailabilityDaysResponse.Day(d.date(), d.state()))
			.toList());
	}

	/** Customers can only book active services (A1); an inactive one is as good as unknown. */
	private ServiceDetails activeService(UUID serviceId) {
		return services.find(serviceId)
			.filter(ServiceDetails::active)
			.orElseThrow(() -> ApiException.notFound("No service with id " + serviceId + "."));
	}

}
