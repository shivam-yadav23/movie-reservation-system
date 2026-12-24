CREATE TABLE movie (
    id bigint NOT NULL,
    genre character varying(255)[],
    movie_language character varying(255),
    movie_length integer NOT NULL,
    movie_name character varying(255),
    release_date date
);
CREATE SEQUENCE movie_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;
CREATE TABLE reservation (
    id bigint NOT NULL,
    amount_paid double precision NOT NULL,
    created_at timestamp(6) without time zone,
    reservation_status character varying(255),
    show_id bigint,
    user_id bigint,
    CONSTRAINT reservation_reservation_status_check CHECK (((reservation_status)::text = ANY ((ARRAY['BOOKED'::character varying, 'CANCELED'::character varying])::text[])))
);
CREATE TABLE reservation_seats_reserved (
    reservation_id bigint NOT NULL,
    seats_reserved_id bigint NOT NULL
);
CREATE SEQUENCE reservation_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;
CREATE TABLE seat (
    id bigint NOT NULL,
    area character varying(255),
    number integer NOT NULL,
    price double precision NOT NULL,
    status character varying(255),
    CONSTRAINT seat_status_check CHECK (((status)::text = ANY ((ARRAY['BOOKED'::character varying, 'UNBOOKED'::character varying])::text[])))
);
CREATE SEQUENCE seat_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;
CREATE TABLE show (
    id bigint NOT NULL,
    end_time timestamp(6) without time zone,
    start_time timestamp(6) without time zone,
    movie_id bigint NOT NULL,
    theater_id bigint
);
CREATE TABLE show_seats (
    show_id bigint NOT NULL,
    seats_id bigint NOT NULL
);
CREATE SEQUENCE show_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;
CREATE TABLE theater (
    id bigint NOT NULL,
    location character varying(255),
    name character varying(255)
);
CREATE SEQUENCE theater_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;
CREATE TABLE users (
    id bigint NOT NULL,
    email character varying(255),
    first_name character varying(255),
    last_name character varying(255),
    password character varying(255),
    role character varying(255),
    username character varying(255),
    CONSTRAINT users_role_check CHECK (((role)::text = ANY ((ARRAY['ROLE_USER'::character varying, 'ROLE_ADMIN'::character varying, 'ROLE_SUPER_ADMIN'::character varying])::text[])))
);
CREATE SEQUENCE users_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;
ALTER TABLE ONLY movie
    ADD CONSTRAINT movie_pkey PRIMARY KEY (id);
ALTER TABLE ONLY reservation
    ADD CONSTRAINT reservation_pkey PRIMARY KEY (id);
ALTER TABLE ONLY seat
    ADD CONSTRAINT seat_pkey PRIMARY KEY (id);
ALTER TABLE ONLY show
    ADD CONSTRAINT show_pkey PRIMARY KEY (id);
ALTER TABLE ONLY theater
    ADD CONSTRAINT theater_pkey PRIMARY KEY (id);
ALTER TABLE ONLY show_seats
    ADD CONSTRAINT ukd0ym0plx7hrd79h5rnpel42du UNIQUE (seats_id);
ALTER TABLE ONLY reservation_seats_reserved
    ADD CONSTRAINT ukp2itsrv4j2j1js5t3tf747i4k UNIQUE (seats_reserved_id);
ALTER TABLE ONLY users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);
ALTER TABLE ONLY reservation_seats_reserved
    ADD CONSTRAINT fk74lrik5nlr315qcm4la5k62ko FOREIGN KEY (seats_reserved_id) REFERENCES seat(id);
ALTER TABLE ONLY reservation_seats_reserved
    ADD CONSTRAINT fk9un9vyny7xa2vnvlanj2p1nno FOREIGN KEY (reservation_id) REFERENCES reservation(id);
ALTER TABLE ONLY show_seats
    ADD CONSTRAINT fka8wto9oxeq6kbmmc7urm71rpm FOREIGN KEY (show_id) REFERENCES show(id);
ALTER TABLE ONLY show_seats
    ADD CONSTRAINT fkgm01bi44xbm9up2j3ol1s9mvk FOREIGN KEY (seats_id) REFERENCES seat(id);
ALTER TABLE ONLY reservation
    ADD CONSTRAINT fkkbhxjaqwcd8ny0ted2wxnfgam FOREIGN KEY (show_id) REFERENCES show(id);
ALTER TABLE ONLY reservation
    ADD CONSTRAINT fkrea93581tgkq61mdl13hehami FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE ONLY show
    ADD CONSTRAINT fkrhrmcxn9g7s7frafoobdc6fsq FOREIGN KEY (theater_id) REFERENCES theater(id);
ALTER TABLE ONLY show
    ADD CONSTRAINT fkrko1v6l96s1pp0gvuit6c7l7q FOREIGN KEY (movie_id) REFERENCES movie(id);
