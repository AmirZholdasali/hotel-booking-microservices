CREATE TABLE roles (
                       id   SMALLINT PRIMARY KEY,
                       name VARCHAR(20) NOT NULL UNIQUE
);

CREATE TABLE users (
                       id            UUID PRIMARY KEY,
                       email         VARCHAR(255) NOT NULL UNIQUE,
                       password_hash VARCHAR(100) NOT NULL,
                       status        VARCHAR(10)  NOT NULL,
                       role_id       SMALLINT     NOT NULL REFERENCES roles (id),
                       created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
                       CONSTRAINT users_status_check CHECK (status IN ('ACTIVE', 'BLOCKED'))
);

CREATE INDEX users_role_id_idx ON users (role_id);