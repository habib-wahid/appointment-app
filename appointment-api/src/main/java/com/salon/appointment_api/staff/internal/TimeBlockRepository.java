package com.salon.appointment_api.staff.internal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TimeBlockRepository extends JpaRepository<TimeBlock, UUID> {

	List<TimeBlock> findByBarberIdAndDateOrderByStartAsc(UUID barberId, LocalDate date);

	List<TimeBlock> findBySalonIdAndDateOrderByStartAscBarberIdAsc(UUID salonId, LocalDate date);

	Optional<TimeBlock> findByIdAndSalonId(UUID id, UUID salonId);

}
