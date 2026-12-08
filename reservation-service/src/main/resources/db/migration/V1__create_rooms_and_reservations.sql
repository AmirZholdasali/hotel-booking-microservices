CREATE TABLE rooms (
                       id UUID PRIMARY KEY,
                       number VARCHAR(20) NOT NULL UNIQUE,
                       type VARCHAR(20) NOT NULL,
                       capacity INTEGER NOT NULL CHECK (capacity > 0),
                       price_per_night NUMERIC(12, 2) NOT NULL CHECK (price_per_night >= 0),
                       active BOOLEAN NOT NULL,
                       version BIGINT NOT NULL DEFAULT 0,
                       CONSTRAINT rooms_type_check
                           CHECK (type IN ('SINGLE', 'DOUBLE', 'SUITE'))
);

CREATE TABLE reservations (
                              id UUID PRIMARY KEY,
                              room_id UUID NOT NULL REFERENCES rooms (id),
                              guest_id UUID NOT NULL,
                              check_in DATE NOT NULL,
                              check_out DATE NOT NULL,
                              status VARCHAR(20) NOT NULL,
                              total_price NUMERIC(12, 2) NOT NULL CHECK (total_price >= 0),
                              version BIGINT NOT NULL DEFAULT 0,
                              CONSTRAINT reservations_dates_check CHECK (check_out > check_in),
                              CONSTRAINT reservations_status_check
                                  CHECK (status IN ('PENDING', 'CONFIRMED', 'CANCELLED'))
);

CREATE INDEX reservations_room_dates_idx
    ON reservations (room_id, check_in, check_out);

CREATE INDEX reservations_guest_id_idx
    ON reservations (guest_id);