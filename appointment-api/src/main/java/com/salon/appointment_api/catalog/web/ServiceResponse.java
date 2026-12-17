package com.salon.appointment_api.catalog.web;

import com.salon.appointment_api.catalog.LocalizedName;
import com.salon.appointment_api.catalog.ServiceDetails;

/** One entry of {@code GET /api/public/services} (C1). Mirrors {@code Service} in types.ts. */
record ServiceResponse(String id, LocalizedName name, String price, int durationMin) {

	static ServiceResponse of(ServiceDetails service) {
		return new ServiceResponse(service.id().toString(), service.name(), service.price().toPlainString(),
				Math.toIntExact(service.duration().toMinutes()));
	}

}
