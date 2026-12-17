package com.salon.appointment_api.staff.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BarberRepository extends JpaRepository<Barber, UUID> {

	List<Barber> findBySalonIdAndActiveTrueOrderByDisplayOrderAscIdAsc(UUID salonId);

	@EntityGraph(attributePaths = { "weeklyHours", "leave" })
	List<Barber> findBySalonIdOrderByDisplayOrderAscIdAsc(UUID salonId);

	Optional<Barber> findByIdAndSalonId(UUID id, UUID salonId);

}
