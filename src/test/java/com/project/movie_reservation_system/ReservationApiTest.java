package com.project.movie_reservation_system;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReservationApiTest extends ApiTestBase {

    private long movieId;
    private long theaterId;
    private CreatedShow show;

    @BeforeEach
    void createShow() throws Exception {
        movieId = createMovie("M", "\"DRAMA\"");
        theaterId = createTheater("T1");
        show = createShow(movieId, theaterId, inDays(1));
    }

    private ResultActions reserve(String token, long showId, String seatIds, String amount) throws Exception {
        return post("/api/v1/reservations/reserve", token, """
                {"showId":%d,"seatIdsToReserve":[%s],"amount":%s}""".formatted(showId, seatIds, amount));
    }

    private String seat(int index) {
        return show.seatIds().get(index).toString();
    }

    private long reserved(ResultActions result) throws Exception {
        return ApiTestBase.<Integer>read(result.andExpect(status().isCreated()), "$.data.id");
    }

    @Test
    void reservationDoesNotExposeAccountDetails() throws Exception {
        ResultActions result = reserve(aliceToken, show.id(), seat(0) + "," + seat(1) + "," + seat(2), "300.3")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.user.username").value("alice"))
                .andExpect(jsonPath("$.data.seatsReserved.length()").value(3))
                .andExpect(jsonPath("$.data.seatsReserved[0].status").value("BOOKED"));
        assertThat(result.andReturn().getResponse().getContentAsString())
                .doesNotContain("password", "alice@example.com", "authorities");
    }

    @Test
    void badBookingsAreRefusedAndLeaveSeatsFree() throws Exception {
        CreatedShow other = createShow(movieId, theaterId, inDays(2));
        reserve(aliceToken, show.id(), seat(0), "1").andExpect(status().isBadRequest());
        reserve(aliceToken, show.id(), "999999", "100.1").andExpect(status().isBadRequest());
        reserve(aliceToken, show.id(), seat(0) + "," + seat(0), "200.2").andExpect(status().isBadRequest());
        reserve(aliceToken, show.id(), other.seatIds().get(0).toString(), "100.1").andExpect(status().isBadRequest());
        reserve(aliceToken, 999_999, seat(0), "100.1").andExpect(status().isBadRequest());
        reserve(aliceToken, show.id(), "", "0").andExpect(status().isBadRequest());
        jdbc.update("update show set start_time = start_time - interval '10 days' where id = ?", other.id());
        reserve(aliceToken, other.id(), other.seatIds().get(0).toString(), "100.1").andExpect(status().isBadRequest());

        reserved(reserve(aliceToken, show.id(), seat(0), "100.10"));
        reserve(bobToken, show.id(), seat(0) + "," + seat(1), "200.2").andExpect(status().isConflict());
        reserved(reserve(bobToken, show.id(), seat(1), "100.1"));
    }

    @Test
    void onlyTheOwnerOrAnAdminCanSeeOrCancel() throws Exception {
        long id = reserved(reserve(aliceToken, show.id(), seat(0), "100.1"));
        get("/api/v1/reservations/reservation/" + id, bobToken).andExpect(status().isNotFound());
        post("/api/v1/reservations/cancel/" + id, bobToken, null).andExpect(status().isNotFound());
        get("/api/v1/reservations/reservation/" + id, aliceToken).andExpect(status().isOk());
        get("/api/v1/reservations/reservation/" + id, adminToken).andExpect(status().isOk());
        post("/api/v1/reservations/cancel/" + id, adminToken, null).andExpect(status().isOk());
    }

    @Test
    void cancelledSeatCanBeBookedAgainAndIsNotFreedTwice() throws Exception {
        long id = reserved(reserve(aliceToken, show.id(), seat(0), "100.1"));
        post("/api/v1/reservations/cancel/" + id, aliceToken, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reservationStatus").value("CANCELED"))
                .andExpect(jsonPath("$.data.seatsReserved[0].status").value("UNBOOKED"));
        reserved(reserve(bobToken, show.id(), seat(0), "100.1"));
        post("/api/v1/reservations/cancel/" + id, aliceToken, null).andExpect(status().isConflict());
        reserve(aliceToken, show.id(), seat(0), "100.1").andExpect(status().isConflict());
    }

    @Test
    void startedShowCannotBeCancelled() throws Exception {
        long id = reserved(reserve(aliceToken, show.id(), seat(0), "100.1"));
        jdbc.update("update show set start_time = start_time - interval '10 days'");
        post("/api/v1/reservations/cancel/" + id, aliceToken, null).andExpect(status().isBadRequest());
    }

    @Test
    void sameSeatIsSoldOnlyOnceUnderLoad() throws Exception {
        int callers = 16;
        for (int round = 0; round < 5; round++) {
            String seatId = seat(round);
            CyclicBarrier start = new CyclicBarrier(callers);
            List<Integer> statuses = runTogether(callers, () -> {
                start.await();
                return reserve(aliceToken, show.id(), seatId, "100.1").andReturn().getResponse().getStatus();
            });
            assertThat(statuses).containsOnly(201, 409);
            assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
        }
        assertThat(jdbc.queryForObject("select count(*) from reservation", Long.class)).isEqualTo(5);
    }

    @Test
    void overlappingShowsCannotBeCreatedUnderLoad() throws Exception {
        String body = showJson(movieId, theaterId, inDays(5));
        CyclicBarrier start = new CyclicBarrier(8);
        List<Integer> statuses = runTogether(8, () -> {
            start.await();
            return post("/api/v1/shows/show/create", adminToken, body).andReturn().getResponse().getStatus();
        });
        assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
        assertThat(statuses).containsOnly(201, 409);
    }

    private static List<Integer> runTogether(int count, Callable<Integer> call) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(count);
        try {
            List<Integer> results = new ArrayList<>();
            for (Future<Integer> future : executor.invokeAll(java.util.Collections.nCopies(count, call))) {
                results.add(future.get());
            }
            return results;
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void usersSeeTheirOwnReservationsAndAdminsCanFilterAndSumThem() throws Exception {
        long id = reserved(reserve(aliceToken, show.id(), seat(0), "100.1"));
        reserved(reserve(aliceToken, show.id(), seat(1), "100.1"));
        reserved(reserve(bobToken, show.id(), seat(2) + "," + seat(3), "200.2"));
        post("/api/v1/reservations/cancel/" + id, aliceToken, null).andExpect(status().isOk());

        get("/api/v1/reservations/user/all", aliceToken).andExpect(jsonPath("$.totalElements").value(2));
        get("/api/v1/reservations/user/all", bobToken).andExpect(jsonPath("$.totalElements").value(1));

        String filter = "/api/v1/reservations/filter";
        get(filter, adminToken).andExpect(jsonPath("$.totalElements").value(2));
        get(filter + "?reservationStatus=CANCELED&userId=" + alice.getId(), adminToken)
                .andExpect(jsonPath("$.totalElements").value(1));
        get(filter + "?movieId=" + movieId + "&theaterId=" + theaterId + "&createdDate=2001-01-01", adminToken)
                .andExpect(jsonPath("$.totalElements").value(0));

        get("/api/v1/reservations/stats", adminToken)
                .andExpect(jsonPath("$.bookedReservations").value(2))
                .andExpect(jsonPath("$.canceledReservations").value(1))
                .andExpect(jsonPath("$.revenue").value(300.30))
                .andExpect(jsonPath("$.canceledAmount").value(100.10));
        get("/api/v1/reservations/stats?theaterId=999999&movieId=" + movieId, adminToken)
                .andExpect(jsonPath("$.revenue").value(0));
    }
}
