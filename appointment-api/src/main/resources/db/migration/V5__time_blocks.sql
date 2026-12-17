-- V5: staff module, backlog 2.3 (A7). Time blocks: ad-hoc unavailable ranges of a barber
-- (lunch, errand, leaving early). Owner: staff. Other modules read blocks through
-- com.salon.appointment_api.staff.Barbers (BarberDaySchedule.timeBlocks); no other module reads
-- this table.
--
-- A block lies within one date and is stored as that date plus wall-clock start/end times in
-- the salon's zone, half-open [start, end): the shape the slot engine needs (BR2). The API
-- takes and returns instants and converts them with the salon's zone. If the owner ever changes
-- the salon's zone, blocks keep their local times (their instants move); bookings do not.

CREATE TABLE barber_time_block (
    id         uuid         PRIMARY KEY,
    salon_id   uuid         NOT NULL,
    barber_id  uuid         NOT NULL REFERENCES barber (id) ON DELETE CASCADE,
    block_date date         NOT NULL,
    start_time time         NOT NULL,
    end_time   time         NOT NULL,
    -- Optional; the BlockTime screen offers Lunch / Errand / Leaving early / Other.
    reason     varchar(100) CHECK (reason IS NULL OR btrim(reason) <> ''),
    CHECK (end_time > start_time),
    -- Blocks of one barber may touch but not overlap. Backs up the app-level check, also
    -- against two owner sessions saving at once. date + time is an immutable timestamp.
    CONSTRAINT barber_time_block_no_overlap
        EXCLUDE USING gist (barber_id WITH =,
                            tsrange(block_date + start_time, block_date + end_time, '[)') WITH &&)
);

CREATE INDEX barber_time_block_salon_date_idx ON barber_time_block (salon_id, block_date, start_time);
