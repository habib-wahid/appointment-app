package com.salon.appointment_api.salon.internal;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface SalonRepository extends JpaRepository<Salon, UUID> {
}
