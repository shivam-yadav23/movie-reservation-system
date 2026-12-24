package com.project.movie_reservation_system;

import com.project.movie_reservation_system.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccessControlTest extends ApiTestBase {

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "POST|/api/v1/movies/create|{\"movieName\":\"M\",\"genre\":[\"DRAMA\"],\"movieLength\":1,\"movieLanguage\":\"H\",\"releaseDate\":\"2026-01-01\"}",
            "PUT|/api/v1/movies/movie/update/1|{\"movieName\":\"M\",\"genre\":[\"DRAMA\"],\"movieLength\":1,\"movieLanguage\":\"H\",\"releaseDate\":\"2026-01-01\"}",
            "DELETE|/api/v1/movies/movie/delete/1|",
            "POST|/api/v1/theaters/theater/create|{\"name\":\"T\",\"location\":\"L\"}",
            "PUT|/api/v1/theaters/theater/update/1|{\"name\":\"T\",\"location\":\"L\"}",
            "DELETE|/api/v1/theaters/theater/delete/1|",
            "POST|/api/v1/shows/show/create|{}",
            "PATCH|/api/v1/shows/show/update/movie/1|{\"movieId\":1}",
            "PATCH|/api/v1/shows/show/update/theatre/1|{\"theaterId\":1}",
            "PATCH|/api/v1/shows/show/update/timings/1|{\"startTime\":\"2030-01-01T10:00:00\",\"endTime\":\"2030-01-01T12:00:00\"}",
            "DELETE|/api/v1/shows/show/delete/1|",
            "GET|/api/v1/reservations/filter|",
            "GET|/api/v1/reservations/stats|"
    })
    void adminEndpointsRejectPlainUsersAndAnonymousCallers(String method, String path, String body) throws Exception {
        call(HttpMethod.valueOf(method), path, aliceToken, body).andExpect(status().isForbidden());
        call(HttpMethod.valueOf(method), path, null, body).andExpect(status().isUnauthorized());
        assertThat(call(HttpMethod.valueOf(method), path, adminToken, body).andReturn().getResponse().getStatus())
                .isNotIn(401, 403);
    }

    @ParameterizedTest
    @CsvSource({
            "GET,/api/v1/users/all", "POST,/api/v1/users/user/promote/alice", "POST,/api/v1/users/user/demote/alice",
            "POST,/api/v1/users/user/disable/alice", "POST,/api/v1/users/user/enable/alice"
    })
    void userManagementIsForSuperAdminOnly(String method, String path) throws Exception {
        call(HttpMethod.valueOf(method), path, aliceToken, null).andExpect(status().isForbidden());
        call(HttpMethod.valueOf(method), path, adminToken, null).andExpect(status().isForbidden());
        call(HttpMethod.valueOf(method), path, superAdminToken, null).andExpect(status().isOk());
    }

    @Test
    void plainUsersCanBrowse() throws Exception {
        for (String path : new String[]{"/api/v1/movies/all", "/api/v1/movies/filter", "/api/v1/theaters/all",
                "/api/v1/shows/all", "/api/v1/shows/filter", "/api/v1/reservations/user/all"}) {
            get(path, aliceToken).andExpect(status().isOk());
        }
    }

    @Test
    void roleChangesTakeEffectAtOnceForExistingTokens() throws Exception {
        get("/api/v1/reservations/stats", aliceToken).andExpect(status().isForbidden());
        post("/api/v1/users/user/promote/alice", superAdminToken, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
        get("/api/v1/reservations/stats", aliceToken).andExpect(status().isOk());
        post("/api/v1/users/user/demote/alice", superAdminToken, null).andExpect(status().isOk());
        get("/api/v1/reservations/stats", aliceToken).andExpect(status().isForbidden());
    }

    @Test
    void disabledUserIsLockedOutAtOnce() throws Exception {
        post("/api/v1/users/user/disable/alice", superAdminToken, null).andExpect(status().isOk());
        get("/api/v1/movies/all", aliceToken).andExpect(status().isUnauthorized());
        post("/auth/login", null, "{\"username\":\"alice\",\"password\":\"" + PASSWORD + "\"}")
                .andExpect(status().isUnauthorized());
        post("/api/v1/users/user/enable/alice", superAdminToken, null).andExpect(status().isOk());
        post("/auth/login", null, "{\"username\":\"alice\",\"password\":\"" + PASSWORD + "\"}")
                .andExpect(status().isOk());
    }

    @Test
    void superAdminCannotBeDemotedByAccident() throws Exception {
        for (String action : new String[]{"promote", "demote", "disable"}) {
            post("/api/v1/users/user/" + action + "/super_user", superAdminToken, null).andExpect(status().isConflict());
        }
        post("/api/v1/users/user/promote/nobody", superAdminToken, null).andExpect(status().isNotFound());
    }

    @Test
    void pageSizeIsLimited() throws Exception {
        get("/api/v1/movies/all?pageSize=100000", aliceToken).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.pageSize").exists());
        get("/api/v1/shows/all?page=-1", aliceToken).andExpect(status().isBadRequest());
    }

    @Test
    void tokenOfDeletedUserIsRejected() throws Exception {
        String token = jwtService.generateToken(User.builder().id(999_999).build());
        get("/api/v1/movies/all", token).andExpect(status().isUnauthorized());
    }
}
