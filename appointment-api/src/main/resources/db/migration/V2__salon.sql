-- V2: salon module (backlog 0.2): salon profile, opening hours, holidays and rule settings
-- (A3, BR3–BR7, BR10, BR11). Owner: salon. Other modules read these through salon's public API
-- (Salons), never from these tables.
--
-- The rule values below are the requirement defaults (docs/requirements/phase-1.md). They are
-- owner-configurable (PUT /api/admin/settings) and must never be hard-coded elsewhere.
-- The range checks here are only sanity guards; the API validates the owner's input more tightly.

CREATE TABLE salon (
    id                     uuid        PRIMARY KEY,
    name                   text        NOT NULL,
    phone                  text        NOT NULL,
    zone_id                text        NOT NULL,
    slot_interval_min      integer     NOT NULL CHECK (slot_interval_min IN (15, 30)),   -- BR3
    buffer_min             integer     NOT NULL CHECK (buffer_min >= 0),                 -- BR4
    booking_window_days    integer     NOT NULL CHECK (booking_window_days >= 1),        -- BR5
    min_notice_min         integer     NOT NULL CHECK (min_notice_min >= 0),             -- BR6
    cancel_cutoff_min      integer     NOT NULL CHECK (cancel_cutoff_min >= 0),          -- BR7
    max_upcoming_per_phone integer     NOT NULL CHECK (max_upcoming_per_phone >= 1),     -- BR10
    no_show_grace_min      integer     NOT NULL CHECK (no_show_grace_min >= 0)           -- BR11
);

-- One row per weekday the salon is open. A weekday without a row is closed (weekly holiday).
CREATE TABLE salon_opening_hours (
    salon_id    uuid        NOT NULL REFERENCES salon (id) ON DELETE CASCADE,
    day_of_week varchar(9)  NOT NULL CHECK (day_of_week IN
                    ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    opens_at    time        NOT NULL,
    closes_at   time        NOT NULL,
    PRIMARY KEY (salon_id, day_of_week),
    CHECK (closes_at > opens_at)
);

-- Dates (in the salon's zone) the whole salon is closed.
CREATE TABLE salon_holiday (
    salon_id uuid NOT NULL REFERENCES salon (id) ON DELETE CASCADE,
    holiday  date NOT NULL,
    PRIMARY KEY (salon_id, holiday)
);

-- Phase 1 has one salon with this fixed id (application.yaml: salon.id).
INSERT INTO salon (id, name, phone, zone_id,
                   slot_interval_min, buffer_min, booking_window_days, min_notice_min,
                   cancel_cutoff_min, max_upcoming_per_phone, no_show_grace_min)
VALUES ('00000000-0000-0000-0000-000000000001', '[SALON NAME]', '[SALON PHONE]', 'Asia/Dhaka',
        30, 5, 7, 30,
        60, 2, 15);

-- Design (Settings screen): open 10 AM to 9 PM, weekly holiday Friday.
INSERT INTO salon_opening_hours (salon_id, day_of_week, opens_at, closes_at)
SELECT '00000000-0000-0000-0000-000000000001', d, '10:00', '21:00'
FROM unnest(ARRAY['SATURDAY', 'SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY']) AS d;
