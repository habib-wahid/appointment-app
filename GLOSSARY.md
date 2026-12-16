# Glossary

Use these terms in code, API paths, messages and docs. Each entry gives the term, then its meaning. "Avoid" lists names not to use.

- **Salon**: one business location. In phase 1 there is exactly one, but every aggregate still carries `salonId`.
- **Owner**: the salon owner, the only admin user in phase 1. Avoid: manager, staff user.
- **Barber**: a person who serves customers. Avoid: stylist, employee.
- **Customer**: a person who books, identified by name + phone number. No account.
- **Service**: something the salon sells, with a price and a fixed duration (haircut, beard trim…). Avoid: product, treatment.
- **Appointment**: one customer, one barber, one or more services, at a start time, with a status. Avoid: reservation, booking (as an entity).
- **Booking**: the *act* of creating an appointment (online or by the owner).
- **Booking code**: short human-readable code shown on screen and in the SMS.
- **Source**: how the appointment was made: `ONLINE`, `WALK_IN`, `PHONE`.
- **Slot**: a candidate start time on the slot interval grid (BR3). A slot is *free* when BR2 holds.
- **Any available**: the customer leaves the barber open; the first free barber for the slot is assigned (C2, BR8). Avoid: random barber, auto barber.
- **Slot interval**: spacing between start times (15 or 30 min).
- **Buffer**: gap after each appointment before the next can start (BR4).
- **Occupied interval**: `[start, start + total service duration + buffer)`. This is what the DB constraint checks for overlap.
- **Working hours**: a barber's weekly schedule. **Off day**: weekly day off. **Leave**: specific dates off.
- **Time block**: an ad-hoc unavailable range for a barber (lunch, errand).
- **Opening hours / holiday**: when the salon as a whole is open or closed.
- **Booking window**: how far ahead customers may book (BR5).
- **Minimum notice**: how soon before start an online booking is still allowed (BR6).
- **Cancellation cutoff**: last moment a customer may cancel or reschedule (BR7).
- **Grace period**: time after start before a no-show may be recorded (BR11).
- **Status**: `BOOKED`, `ARRIVED`, `COMPLETED`, `CANCELLED`, `NO_SHOW`.
- **Today's view**: the owner's per-barber timeline for the current day.
