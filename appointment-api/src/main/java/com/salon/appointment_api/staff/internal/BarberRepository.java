package com.salon.appointment_api.staff.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface BarberRepository extends JpaRepository<Barber, UUID> {

	List<Barber> findBySalonIdAndActiveTrueOrderByDisplayOrderAscIdAsc(UUID salonId);

	@EntityGraph(attributePaths = { "weeklyHours", "leave" })
	List<Barber> findBySalonIdOrderByDisplayOrderAscIdAsc(UUID salonId);

	Optional<Barber> findByIdAndSalonId(UUID id, UUID salonId);

	/**
	 * The barber, with a write lock on its row until the transaction ends. Saving a time block
	 * takes it so the booking check and the insert are not overtaken by a concurrent booking,
	 * which takes a shared lock on the same row through staff's public API (backlog 2.6).
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select b from Barber b where b.id = :id and b.salonId = :salonId")
	Optional<Barber> lockByIdAndSalonId(UUID id, UUID salonId);

}
