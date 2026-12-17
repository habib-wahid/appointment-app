package com.salon.appointment_api.staff.internal;

import java.time.DayOfWeek;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * Aggregate root: a barber with weekly working hours, a weekly off day and leave (A2).
 * Time blocks (A7, backlog 2.3) are kept in their own table, not in this aggregate.
 */
@Entity
@Table(name = "barber")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Barber {

	@Id
	private UUID id;

	@Column(name = "salon_id", nullable = false, updatable = false)
	private UUID salonId;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false)
	private boolean active;

	@Column(name = "display_order", nullable = false)
	private int displayOrder;

	@Enumerated(EnumType.STRING)
	@Column(name = "weekly_off_day", length = 9)
	private @Nullable DayOfWeek weeklyOffDay;

	@ElementCollection
	@CollectionTable(name = "barber_working_hours", joinColumns = @JoinColumn(name = "barber_id"))
	private Set<WorkingHours> weeklyHours = new HashSet<>();

	@ElementCollection
	@CollectionTable(name = "barber_leave", joinColumns = @JoinColumn(name = "barber_id"))
	private Set<Leave> leave = new HashSet<>();

	/** Replaces everything the owner edits on the barber screen. Input is already validated. */
	void update(BarberChange change) {
		this.name = Objects.requireNonNull(change.name(), "name").strip();
		this.active = change.active();
		this.displayOrder = change.displayOrder();
		this.weeklyOffDay = change.offDay();
		this.weeklyHours.retainAll(change.weeklyHours());
		this.weeklyHours.addAll(change.weeklyHours());
		this.leave.retainAll(change.leave());
		this.leave.addAll(change.leave());
	}

}
