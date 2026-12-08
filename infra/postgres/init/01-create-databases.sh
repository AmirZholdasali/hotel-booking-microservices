#!/bin/bash
set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<EOSQL
CREATE USER identity_user WITH PASSWORD '${IDENTITY_DB_PASSWORD}';
CREATE DATABASE identity OWNER identity_user;
CREATE USER reservation_user WITH PASSWORD '${RESERVATION_DB_PASSWORD}';
CREATE DATABASE reservation OWNER reservation_user;
EOSQL