package com.salon.appointment_api.catalog.web;

import com.salon.appointment_api.catalog.LocalizedName;
import com.salon.appointment_api.catalog.ServiceDetails;

/** Owner's view of a service, inactive ones included (A1). Mirrors {@code AdminService} in types.ts. */
record AdminServiceResponse(String id, LocalizedName name, String price, int durationMin, boolean active) {

	static AdminServiceResponse of(ServiceDetails service) {
		return new AdminServiceResponse(service.id().toString(), service.name(), service.price().toPlainString(),
				Math.toIntExact(service.duration().toMinutes()), service.active());
	}

}
