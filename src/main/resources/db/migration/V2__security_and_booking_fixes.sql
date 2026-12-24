DO $$
DECLARE duplicates text;
BEGIN
    SELECT string_agg(value, ', ') INTO duplicates
    FROM (SELECT lower(username) AS value FROM users GROUP BY lower(username) HAVING count(*) > 1) d;
    IF duplicates IS NOT NULL THEN
        RAISE EXCEPTION 'Duplicate usernames must be resolved before upgrading: %', duplicates;
    END IF;

    SELECT string_agg(value, ', ') INTO duplicates
    FROM (SELECT lower(email) AS value FROM users GROUP BY lower(email) HAVING count(*) > 1) d;
    IF duplicates IS NOT NULL THEN
        RAISE EXCEPTION 'Duplicate emails must be resolved before upgrading: %', duplicates;
    END IF;
END $$;

ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;
UPDATE users SET role = substring(role FROM 6) WHERE role LIKE 'ROLE\_%';
ALTER TABLE users ALTER COLUMN role SET NOT NULL;
ALTER TABLE users ADD CONSTRAINT users_role_check CHECK (role IN ('USER', 'ADMIN', 'SUPER_ADMIN'));

ALTER TABLE users
    ADD COLUMN enabled boolean NOT NULL DEFAULT true,
    ADD COLUMN failed_login_attempts integer NOT NULL DEFAULT 0,
    ADD COLUMN locked_until timestamp(6) with time zone,
    ADD COLUMN token_version integer NOT NULL DEFAULT 0;
CREATE UNIQUE INDEX uk_users_username ON users (lower(username));
CREATE UNIQUE INDEX uk_users_email ON users (lower(email));

CREATE SEQUENCE refresh_token_seq START WITH 1 INCREMENT BY 50;
CREATE TABLE refresh_token (
    id bigint PRIMARY KEY,
    user_id bigint NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash varchar(64) NOT NULL UNIQUE,
    created_at timestamp(6) with time zone NOT NULL,
    expires_at timestamp(6) with time zone NOT NULL,
    used_at timestamp(6) with time zone
);
CREATE INDEX idx_refresh_token_user ON refresh_token (user_id);
CREATE INDEX idx_refresh_token_expires ON refresh_token (expires_at);

ALTER TABLE seat ALTER COLUMN price TYPE numeric(12, 2) USING round(price::numeric, 2);
ALTER TABLE reservation ALTER COLUMN amount_paid TYPE numeric(12, 2) USING round(amount_paid::numeric, 2);

ALTER TABLE seat ADD COLUMN show_id bigint REFERENCES show (id);
UPDATE seat s SET show_id = ss.show_id FROM show_seats ss WHERE ss.seats_id = s.id;
UPDATE seat s SET show_id = r.show_id
FROM reservation_seats_reserved rs JOIN reservation r ON r.id = rs.reservation_id
WHERE rs.seats_reserved_id = s.id AND s.show_id IS NULL;
DELETE FROM seat WHERE show_id IS NULL;
ALTER TABLE seat ALTER COLUMN show_id SET NOT NULL;
DROP TABLE show_seats;

DO $$
DECLARE c record;
BEGIN
    FOR c IN SELECT conname FROM pg_constraint
             WHERE conrelid = 'reservation_seats_reserved'::regclass AND contype = 'u'
    LOOP
        EXECUTE format('ALTER TABLE reservation_seats_reserved DROP CONSTRAINT %I', c.conname);
    END LOOP;
END $$;
ALTER TABLE reservation_seats_reserved ADD PRIMARY KEY (reservation_id, seats_reserved_id);

UPDATE movie SET genre = array_replace(genre, 'HORRER', 'HORROR') WHERE 'HORRER' = ANY (genre);

CREATE INDEX idx_seat_show ON seat (show_id);
CREATE INDEX idx_show_movie ON show (movie_id);
CREATE INDEX idx_show_theater_start ON show (theater_id, start_time);
CREATE INDEX idx_reservation_user ON reservation (user_id);
CREATE INDEX idx_reservation_show ON reservation (show_id);
CREATE INDEX idx_reservation_seat ON reservation_seats_reserved (seats_reserved_id);
