package com.salon.appointment_api.catalog.internal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

import com.salon.appointment_api.catalog.LocalizedName;
import com.salon.appointment_api.catalog.ServiceDetails;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.springframework.data.domain.Persistable;

/** Something the salon sells (GLOSSARY: Service). Aggregate root of the catalog module. */
@Entity
@Table(name = "service")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Service implements Persistable<UUID> {

	@Id
	private UUID id;

	@Column(name = "salon_id", nullable = false, updatable = false)
	private UUID salonId;

	@Column(name = "name_bn", nullable = false)
	private String nameBn;

	@Column(name = "name_en", nullable = false)
	private String nameEn;

	@Column(name = "duration_min", nullable = false)
	private int durationMin;

	@Column(name = "price", nullable = false, precision = 10, scale = 2)
	private BigDecimal price;

	@Column(name = "active", nullable = false)
	private boolean active;

	@Column(name = "display_order", nullable = false)
	private int displayOrder;

	/** The id is assigned here, so tell Spring Data when to insert instead of merge. */
	@Transient
	@Getter(AccessLevel.NONE)
	private boolean isNew;

	public static Service create(UUID salonId, LocalizedName name, BigDecimal price, int durationMin, boolean active,
			int displayOrder) {
		Service service = new Service();
		service.id = UUID.randomUUID();
		service.isNew = true;
		service.salonId = Objects.requireNonNull(salonId, "salonId");
		service.displayOrder = displayOrder;
		service.change(name, price, durationMin, active);
		return service;
	}

	/** Owner edit (A1). New values apply to new bookings only; booking keeps what was booked. */
	public void change(LocalizedName name, BigDecimal price, int durationMin, boolean active) {
		Objects.requireNonNull(name, "name");
		if (durationMin <= 0) {
			throw new IllegalArgumentException("Duration must be positive: " + durationMin);
		}
		if (price.signum() < 0) {
			throw new IllegalArgumentException("Price must not be negative: " + price);
		}
		this.nameBn = name.bn().strip();
		this.nameEn = name.en().strip();
		this.price = price.setScale(2, RoundingMode.UNNECESSARY);
		this.durationMin = durationMin;
		this.active = active;
	}

	@Override
	public boolean isNew() {
		return isNew;
	}

	@PostLoad
	@PostPersist
	void markNotNew() {
		this.isNew = false;
	}

	public LocalizedName name() {
		return new LocalizedName(nameBn, nameEn);
	}

	public ServiceDetails toDetails() {
		return new ServiceDetails(id, salonId, name(), price.setScale(2), Duration.ofMinutes(durationMin), active);
	}

}
