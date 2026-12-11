CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO users (id, email, password_hash, status, role_id) VALUES
                                                                  ('11111111-1111-4111-8111-111111111111', 'guest@hotel.test',
                                                                   crypt('Guest12345', gen_salt('bf', 10)), 'ACTIVE', 1),
                                                                  ('22222222-2222-4222-8222-222222222222', 'staff@hotel.test',
                                                                   crypt('Staff12345', gen_salt('bf', 10)), 'ACTIVE', 2),
                                                                  ('33333333-3333-4333-8333-333333333333', 'admin@hotel.test',
                                                                   crypt('Admin12345', gen_salt('bf', 10)), 'ACTIVE', 3);