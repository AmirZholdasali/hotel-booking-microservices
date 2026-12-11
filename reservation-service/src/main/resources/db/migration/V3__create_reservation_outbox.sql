CREATE TABLE reservation_outbox (
                                    event_id UUID PRIMARY KEY,
                                    reservation_id UUID NOT NULL REFERENCES reservations (id),
                                    guest_id UUID NOT NULL,
                                    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX reservation_outbox_order_idx
    ON reservation_outbox (occurred_at, event_id);