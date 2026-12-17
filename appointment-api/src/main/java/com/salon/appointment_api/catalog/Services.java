package com.salon.appointment_api.catalog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Read-only access to the salon's services, for booking and scheduling. Owner edits go
 * through {@code /api/admin/services}.
 */
public interface Services {

	/**
	 * The service with this id in the current salon, active or not. Callers that book must
	 * check {@link ServiceDetails#active()} themselves.
	 */
	Optional<ServiceDetails> find(UUID serviceId);

	/** Active services of the current salon, in display order (C1). */
	List<ServiceDetails> activeServices();

}
