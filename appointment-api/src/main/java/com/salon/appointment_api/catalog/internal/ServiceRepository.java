package com.salon.appointment_api.catalog.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ServiceRepository extends JpaRepository<Service, UUID> {

	Optional<Service> findByIdAndSalonId(UUID id, UUID salonId);

	List<Service> findBySalonIdOrderByDisplayOrderAscNameEnAsc(UUID salonId);

	List<Service> findBySalonIdAndActiveTrueOrderByDisplayOrderAscNameEnAsc(UUID salonId);

	@Query("select coalesce(max(s.displayOrder), 0) from Service s where s.salonId = :salonId")
	int maxDisplayOrder(UUID salonId);

}
