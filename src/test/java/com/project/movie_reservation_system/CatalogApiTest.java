package com.project.movie_reservation_system;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CatalogApiTest extends ApiTestBase {

    @Test
    void moviesCanBeFiltered() throws Exception {
        createMovie("Night Train", "\"HORROR\",\"DRAMA\"");
        createMovie("Day Train", "\"COMEDY\"");
        createMovie("100% Love", "\"ROMANCE\"");
        get("/api/v1/movies/filter?name=train", aliceToken).andExpect(jsonPath("$.totalElements").value(2));
        get("/api/v1/movies/filter?genre=HORROR", aliceToken).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.currentPageData[0].movieName").value("Night Train"))
                .andExpect(jsonPath("$.currentCount").value(1));
        get("/api/v1/movies/filter?language=hindi&genre=COMEDY", aliceToken)
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/v1/movies/filter").param("name", "%")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(jsonPath("$.totalElements").value(1));
        get("/api/v1/movies/filter?genre=NOPE", aliceToken).andExpect(status().isBadRequest());
    }

    @Test
    void movieCanBeUpdatedAndDeleted() throws Exception {
        long id = createMovie("Before", "\"DRAMA\"");
        call(HttpMethod.PUT, "/api/v1/movies/movie/update/" + id, adminToken, """
                {"movieName":"After","genre":["ACTION"],"movieLength":90,"movieLanguage":"English","releaseDate":"2026-02-02"}
                """).andExpect(status().isOk());
        get("/api/v1/movies/movie/" + id, aliceToken).andExpect(jsonPath("$.data.movieName").value("After"))
                .andExpect(jsonPath("$.data.genre[0]").value("ACTION"));
        call(HttpMethod.DELETE, "/api/v1/movies/movie/delete/" + id, adminToken, null).andExpect(status().isNoContent());
        call(HttpMethod.DELETE, "/api/v1/movies/movie/delete/" + id, adminToken, null).andExpect(status().isNotFound());
    }

    @Test
    void theaterUpdateChangesTheLocation() throws Exception {
        long id = createTheater("T");
        call(HttpMethod.PUT, "/api/v1/theaters/theater/update/" + id, adminToken,
                "{\"name\":\"T2\",\"location\":\"Mumbai\"}").andExpect(jsonPath("$.data.location").value("Mumbai"));
        get("/api/v1/theaters/location/mumbai", aliceToken).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void showsCanBeFilteredByEachFieldAlone() throws Exception {
        long movie = createMovie("M", "\"DRAMA\"");
        long first = createTheater("T1");
        long second = createTheater("T2");
        createShow(movie, first, inDays(1));
        createShow(movie, second, inDays(2));
        get("/api/v1/shows/filter?theaterId=" + first, aliceToken).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.currentPageData[0].movie.movieName").value("M"))
                .andExpect(jsonPath("$.currentPageData[0].seats").doesNotExist());
        get("/api/v1/shows/filter?movieId=" + movie, aliceToken).andExpect(jsonPath("$.totalElements").value(2));
        get("/api/v1/shows/filter?showDate=" + inDays(2).toLocalDate(), aliceToken)
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void showsInOneTheaterMayNotOverlap() throws Exception {
        long movie = createMovie("M", "\"DRAMA\"");
        long theater = createTheater("T1");
        createShow(movie, theater, inDays(1));
        post("/api/v1/shows/show/create", adminToken, showJson(movie, theater, inDays(1).plusHours(1)))
                .andExpect(status().isConflict());
        createShow(movie, theater, inDays(1).plusHours(2));
        createShow(movie, createTheater("T2"), inDays(1));
    }

    @Test
    void showInputIsValidated() throws Exception {
        long movie = createMovie("M", "\"DRAMA\"");
        long theater = createTheater("T1");
        post("/api/v1/shows/show/create", adminToken, showJson(movie, theater, inDays(-1)))
                .andExpect(status().isBadRequest());
        post("/api/v1/shows/show/create", adminToken, showJson(movie, 999_999, inDays(1)))
                .andExpect(status().isBadRequest());
        post("/api/v1/shows/show/create", adminToken, showJson(movie, theater, inDays(1)).replace("100.10", "-5"))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("select count(*) from seat", Long.class)).isZero();
    }

    @Test
    void showCanBeChangedUntilItHasBookings() throws Exception {
        long movie = createMovie("M", "\"DRAMA\"");
        long other = createMovie("Other", "\"DRAMA\"");
        long theater = createTheater("T1");
        CreatedShow show = createShow(movie, theater, inDays(1));
        String base = "/api/v1/shows/show/update/";
        call(HttpMethod.PATCH, base + "movie/" + show.id(), adminToken, "{\"movieId\":" + other + "}")
                .andExpect(jsonPath("$.data.movie.movieName").value("Other"));
        call(HttpMethod.PATCH, base + "theatre/" + show.id(), adminToken,
                "{\"theaterId\":" + createTheater("T2") + "}").andExpect(jsonPath("$.data.theater.name").value("T2"));
        String timings = "{\"startTime\":\"" + inDays(1).plusHours(1) + "\",\"endTime\":\"" + inDays(1).plusHours(3) + "\"}";
        call(HttpMethod.PATCH, base + "timings/" + show.id(), adminToken, timings).andExpect(status().isOk());

        post("/api/v1/reservations/reserve", aliceToken, """
                {"showId":%d,"seatIdsToReserve":[%d],"amount":100.1}""".formatted(show.id(), show.seatIds().get(0)))
                .andExpect(status().isCreated());
        call(HttpMethod.PATCH, base + "timings/" + show.id(), adminToken, timings).andExpect(status().isConflict());
        call(HttpMethod.DELETE, "/api/v1/shows/show/delete/" + show.id(), adminToken, null)
                .andExpect(status().isConflict());
    }

    @Test
    void deletingChecksWhatStillDependsOnIt() throws Exception {
        long movie = createMovie("M", "\"DRAMA\"");
        long theater = createTheater("T1");
        CreatedShow show = createShow(movie, theater, inDays(1));
        call(HttpMethod.DELETE, "/api/v1/movies/movie/delete/" + movie, adminToken, null).andExpect(status().isConflict());
        call(HttpMethod.DELETE, "/api/v1/theaters/theater/delete/" + theater, adminToken, null)
                .andExpect(status().isConflict());
        call(HttpMethod.DELETE, "/api/v1/shows/show/delete/" + show.id(), adminToken, null)
                .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("select count(*) from seat", Long.class)).isZero();
        call(HttpMethod.DELETE, "/api/v1/theaters/theater/delete/" + theater, adminToken, null)
                .andExpect(status().isNoContent());
    }
}
