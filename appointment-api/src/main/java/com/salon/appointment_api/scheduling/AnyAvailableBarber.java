package com.salon.appointment_api.scheduling;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

/**
 * "Any available" (C2, BR8): free start times across several barbers, each with the barber BR8
 * assigns. Pure domain logic: no persistence, no Spring.
 *
 * <p>BR8 says "any available" assigns <em>the first free barber for the slot</em>. Here "first"
 * means the first barber in {@link AnyAvailableQuery#barbers()} order for whom the start time is
 * free. The caller decides that order and must keep it stable, so the same inputs always give the
 * same barber. Each call reads "now" once, so every barber is judged against the same instant.
 *
 * <p>Whether a start time is free for a barber is decided only by {@link SlotEngine} (BR2, BR9: one
 * slot check). This class never checks fit itself; it only combines the engine's answers. It
 * therefore inherits the engine's handling of DST overlaps, which does not arise in Asia/Dhaka.
 */
public class AnyAvailableBarber {

	private final SlotEngine slotEngine;

	public AnyAvailableBarber(SlotEngine slotEngine) {
		this.slotEngine = Objects.requireNonNull(slotEngine, "slotEngine");
	}

	/**
	 * Returns every start time on {@code query.date()} that is free for at least one candidate
	 * barber, ascending, each once, with the first free barber in candidate order (BR8).
	 */
	public List<AssignedSlot> freeStartTimes(AnyAvailableQuery query) {
		Instant now = slotEngine.now();
		Map<Instant, AssignedSlot> byStart = new TreeMap<>();
		for (CandidateBarber barber : query.barbers()) {
			for (ZonedDateTime start : slotEngine.freeStartTimes(query.forBarber(barber), now)) {
				// putIfAbsent keeps the earlier candidate: the first free barber wins (BR8).
				byStart.putIfAbsent(start.toInstant(), new AssignedSlot(start, barber.barberId()));
			}
		}
		return new ArrayList<>(byStart.values());
	}

	/**
	 * Returns the barber BR8 assigns to {@code start}: the first candidate for whom
	 * {@link SlotEngine#isFree} holds, or empty if the start is free for no candidate. Use it to
	 * re-check a chosen "any available" start before insert; it agrees with {@link #freeStartTimes}.
	 */
	public Optional<UUID> assign(AnyAvailableQuery query, Instant start) {
		Instant now = slotEngine.now();
		return query.barbers().stream()
				.filter(barber -> slotEngine.isFree(query.forBarber(barber), start, now))
				.map(CandidateBarber::barberId)
				.findFirst();
	}

}
