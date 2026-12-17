-- V4: staff module, backlog 2.2 (A2). Barbers, weekly working hours, weekly off day, leave.
-- Owner: staff. Other modules refer to a barber by id only and read it through
-- com.salon.appointment_api.staff.Barbers; no other module reads these tables.
-- Time blocks (A7, backlog 2.3) get their own table, barber_time_block, in a later migration.

CREATE TABLE barber (
    id             uuid         PRIMARY KEY,
    salon_id       uuid         NOT NULL,
    name           varchar(100) NOT NULL CHECK (btrim(name) <> ''),
    active         boolean      NOT NULL DEFAULT true,
    -- Order of the barber list, and the order "any available" tries barbers in (BR8).
    -- Ties are broken by id (see the BR8 open question in docs/requirements/phase-1.md).
    display_order  integer      NOT NULL CHECK (display_order >= 0),
    -- Weekly off day (java.time.DayOfWeek name); NULL = no weekly off day.
    weekly_off_day varchar(9)   CHECK (weekly_off_day IN
        ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'))
);

CREATE INDEX barber_salon_order_idx ON barber (salon_id, display_order, id);

-- Working hours: one row per window. A weekday may have several (split shift); a weekday
-- without rows is not worked. Wall-clock times in the salon's zone, half-open [start, end).
-- The app rejects overlapping windows on the same day and windows on the weekly off day.
CREATE TABLE barber_working_hours (
    barber_id   uuid       NOT NULL REFERENCES barber (id) ON DELETE CASCADE,
    day_of_week varchar(9) NOT NULL CHECK (day_of_week IN
        ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    start_time  time       NOT NULL,
    end_time    time       NOT NULL,
    PRIMARY KEY (barber_id, day_of_week, start_time),
    CHECK (end_time > start_time)
);

-- Leave: inclusive date ranges in the salon's zone (a single day has start_date = end_date).
-- Ranges of one barber may not overlap; the exclusion constraint (btree_gist, V1) backs up
-- the app-level check.
CREATE TABLE barber_leave (
    barber_id  uuid NOT NULL REFERENCES barber (id) ON DELETE CASCADE,
    start_date date NOT NULL,
    end_date   date NOT NULL,
    PRIMARY KEY (barber_id, start_date),
    CHECK (end_date >= start_date),
    CONSTRAINT barber_leave_no_overlap
        EXCLUDE USING gist (barber_id WITH =, daterange(start_date, end_date, '[]') WITH &&)
);

-- Seed: the canvas barbers for the single phase-1 salon (salon.id default). Hours match the
-- Settings and BarberEdit artboards; all three are off on Friday.
INSERT INTO barber (id, salon_id, name, active, display_order, weekly_off_day) VALUES
    ('00000000-0000-0000-0000-0000000000b1', '00000000-0000-0000-0000-000000000001', 'Rahim', true, 1, 'FRIDAY'),
    ('00000000-0000-0000-0000-0000000000b2', '00000000-0000-0000-0000-000000000001', 'Karim', true, 2, 'FRIDAY'),
    ('00000000-0000-0000-0000-0000000000b3', '00000000-0000-0000-0000-000000000001', 'Sajib', true, 3, 'FRIDAY');

INSERT INTO barber_working_hours (barber_id, day_of_week, start_time, end_time)
SELECT b.id, d.day, b.start_time, b.end_time
FROM (VALUES
        ('00000000-0000-0000-0000-0000000000b1'::uuid, time '10:00', time '20:00'),
        ('00000000-0000-0000-0000-0000000000b2'::uuid, time '10:00', time '21:00')
     ) AS b (id, start_time, end_time)
CROSS JOIN (VALUES ('SATURDAY'), ('SUNDAY'), ('MONDAY'), ('TUESDAY'), ('WEDNESDAY'), ('THURSDAY')) AS d (day);

INSERT INTO barber_working_hours (barber_id, day_of_week, start_time, end_time) VALUES
    ('00000000-0000-0000-0000-0000000000b3', 'SATURDAY',  '10:00', '18:00'),
    ('00000000-0000-0000-0000-0000000000b3', 'SUNDAY',    '10:00', '18:00'),
    ('00000000-0000-0000-0000-0000000000b3', 'MONDAY',    '10:00', '18:00'),
    ('00000000-0000-0000-0000-0000000000b3', 'TUESDAY',   '10:00', '18:00'),
    ('00000000-0000-0000-0000-0000000000b3', 'WEDNESDAY', '14:00', '21:00'),
    ('00000000-0000-0000-0000-0000000000b3', 'THURSDAY',  '10:00', '18:00');
