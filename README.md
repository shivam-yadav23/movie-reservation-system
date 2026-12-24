## Movie Reservation System

Spring Boot 3 / Java 17 / PostgreSQL backend for browsing movies and booking seats.

### Running it

1. Create the database: `createdb movie-reservation-system`
2. `cp .env.example .env` and fill it in. The application does not start without a database login,
   a `JWT_SECRET` (`openssl rand -base64 32`) and, on the first start, a `SUPER_ADMIN_PASSWORD`
   of at least 12 characters. `CORS_ALLOWED_ORIGINS` is a comma-separated list of front-end addresses. Never commit `.env`.
3. `./mvnw spring-boot:run`

In production set the same names as environment variables instead of using a `.env` file, put the application
behind HTTPS, and limit requests per IP address at the proxy or gateway (the application itself only limits
failed logins per account).

**Upgrading a database made by an earlier version:** back it up first (`pg_dump`). Flyway then upgrades it on the
next start. It stops without changing anything if two accounts share a username or email.

### Roles

| Role | Can do |
|---|---|
| `USER` | Browse movies, theaters and shows; book seats; see and cancel own reservations |
| `ADMIN` | The above, plus manage movies, theaters and shows; see and cancel all reservations; statistics |
| `SUPER_ADMIN` | The above, plus list, promote, demote, disable and enable users |

Endpoints are marked with `@AdminOnly` or `@SuperAdminOnly`. In addition, `SecurityConfig` makes every write to
movies, theaters and shows admin-only, even if an annotation is forgotten.

### How login works

- `/auth/login` returns an access token (`token`, 15 minutes) and a `refreshToken` (7 days, single use).
  Send the first one as `Authorization: Bearer <token>`, and exchange the second at `/auth/refresh`.
- Using a refresh token twice ends all sessions of that user, because it means the token was copied.
- Five wrong passwords lock the account for 15 minutes.
- Role changes, disabling a user and changing a password take effect at once. Logout ends the refresh token;
  the access token runs out by itself within 15 minutes.

### How double booking is prevented

Booking locks the seat rows in PostgreSQL until the transaction is committed. This also works with several
instances of the application. No cache is used: every request reads the current state from the database.

### API

| Method and path | Who |
|---|---|
| `POST /auth/signup`, `/auth/login`, `/auth/refresh`, `/auth/logout` | everyone |
| `GET /api/v1/users/user/me`, `POST /api/v1/users/user/change-password` | logged in |
| `GET /api/v1/users/all?page=&size=` | super admin |
| `POST /api/v1/users/user/{promote,demote,disable,enable}/{username}` | super admin |
| `GET /api/v1/movies/all`, `/movies/movie/{id}`, `/movies/filter?name=&genre=&language=` | logged in |
| `POST /api/v1/movies/create`, `PUT /movies/movie/update/{id}`, `DELETE /movies/movie/delete/{id}` | admin |
| `GET /api/v1/theaters/all`, `/theaters/theater/{id}`, `/theaters/location/{location}` | logged in |
| `POST /api/v1/theaters/theater/create`, `PUT /theaters/theater/update/{id}`, `DELETE /theaters/theater/delete/{id}` | admin |
| `GET /api/v1/shows/all`, `/shows/show/{id}` (with seats), `/shows/filter?theaterId=&movieId=&showDate=` | logged in |
| `POST /api/v1/shows/show/create`, `PATCH /shows/show/update/{movie,theatre,timings}/{id}`, `DELETE /shows/show/delete/{id}` | admin |
| `POST /api/v1/reservations/reserve`, `GET /reservations/user/all` | logged in |
| `GET /api/v1/reservations/reservation/{id}`, `POST /reservations/cancel/{id}` | owner or admin |
| `GET /api/v1/reservations/filter?theaterId=&movieId=&userId=&reservationStatus=&createdDate=`, `/reservations/stats` | admin |
| `GET /actuator/health` | everyone |

Lists take `page` and `size` (`pageSize` for `/movies/all`), at most 100 per page.
Errors always look like `{"timestamp", "status", "error", "message", "path", "fieldErrors"}`.

### Tests

The tests need PostgreSQL. They empty all tables, so they only run on a database whose name ends in `_test`:

    createdb movie_reservation_test
    ./mvnw test

They use the database login from `.env`; override it with `TEST_DB_URL`, `TEST_DB_USERNAME` and `TEST_DB_PASSWORD`.
