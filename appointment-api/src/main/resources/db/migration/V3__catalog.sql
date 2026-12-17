-- V3: service catalog (backlog 2.1, A1, C1). Owner: catalog module.
--
-- No foreign key to the salon module's table: modules refer to each other's aggregates by id only
-- (docs/architecture/modules.md, Persistence). Services are never hard-deleted; the owner
-- deactivates them (active = false), so later appointments can keep pointing at them.
CREATE TABLE service (
    id            uuid          PRIMARY KEY,
    salon_id      uuid          NOT NULL,
    name_bn       varchar(100)  NOT NULL CHECK (btrim(name_bn) <> ''),
    name_en       varchar(100)  NOT NULL CHECK (btrim(name_en) <> ''),
    duration_min  integer       NOT NULL CHECK (duration_min > 0),
    price         numeric(10,2) NOT NULL CHECK (price >= 0),
    active        boolean       NOT NULL DEFAULT true,
    -- Order on the customer's "Choose a service" list. Not owner-editable yet (no design for it);
    -- new services go to the end.
    display_order integer       NOT NULL
);

CREATE INDEX service_salon_order_idx ON service (salon_id, display_order);

-- Phase 1 salon (salon.id, 00000000-0000-0000-0000-000000000001). The five services from the
-- UI canvas; prices and durations are the canvas sample values until the owner confirms the
-- real list (open question in docs/requirements/phase-1.md). The owner can change them in A1.
INSERT INTO service (id, salon_id, name_bn, name_en, duration_min, price, active, display_order) VALUES
    ('00000000-0000-0000-0001-000000000001', '00000000-0000-0000-0000-000000000001', 'চুল কাটা',          'Haircut',         30, 300.00, true, 1),
    ('00000000-0000-0000-0001-000000000002', '00000000-0000-0000-0000-000000000001', 'দাড়ি ছাঁটা',        'Beard trim',      15, 150.00, true, 2),
    ('00000000-0000-0000-0001-000000000003', '00000000-0000-0000-0000-000000000001', 'চুল কাটা + দাড়ি',   'Haircut + beard', 45, 400.00, true, 3),
    ('00000000-0000-0000-0001-000000000004', '00000000-0000-0000-0000-000000000001', 'ক্লিন শেভ',          'Clean shave',     20, 200.00, true, 4),
    ('00000000-0000-0000-0001-000000000005', '00000000-0000-0000-0000-000000000001', 'ফেসিয়াল',           'Facial',          30, 500.00, true, 5);
