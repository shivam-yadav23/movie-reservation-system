package com.project.movie_reservation_system;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthApiTest extends ApiTestBase {

    private static final String ME = "/api/v1/users/user/me";

    private ResultActions login(String username, String password) throws Exception {
        return post("/auth/login", null, """
                {"username":"%s","password":"%s"}""".formatted(username, password));
    }

    private static String refreshBody(String token) {
        return "{\"refreshToken\":\"" + token + "\"}";
    }

    @Test
    void signupReturnsWorkingTokenAndAlwaysCreatesPlainUser() throws Exception {
        ResultActions result = post("/auth/signup", null, """
                {"username":"carol","password":"secret123","email":"carol@example.com","firstName":"Carol","role":"ADMIN"}
                """).andExpect(status().isCreated());
        get(ME, read(result, "$.token")).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void signupRejectsBadInputAndTakenNames() throws Exception {
        post("/auth/signup", null, """
                {"username":"x","password":"short","email":"nope","firstName":""}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
        post("/auth/signup", null, """
                {"username":"ALICE","password":"secret123","email":"other@example.com","firstName":"A"}""")
                .andExpect(status().isConflict());
    }

    @Test
    void wrongPasswordAndUnknownUserLookTheSame() throws Exception {
        String wrongPassword = read(login("alice", "wrong").andExpect(status().isUnauthorized()), "$.message");
        String unknownUser = read(login("nobody", "wrong").andExpect(status().isUnauthorized()), "$.message");
        assertThat(wrongPassword).isEqualTo(unknownUser);
    }

    @Test
    void accountLocksAfterRepeatedFailuresAndOpensAgainLater() throws Exception {
        for (int i = 0; i < 3; i++) {
            login("alice", "wrong").andExpect(status().isUnauthorized());
        }
        login("alice", PASSWORD).andExpect(status().isUnauthorized());
        login("bob", PASSWORD).andExpect(status().isOk());

        jdbc.update("update users set locked_until = now() - interval '1 second' where username = 'alice'");
        login("alice", "wrong").andExpect(status().isUnauthorized());
        login("alice", PASSWORD).andExpect(status().isOk());
        assertThat(userRepository.findById(alice.getId()).orElseThrow().getFailedLoginAttempts()).isZero();
    }

    @Test
    void missingOrInvalidTokenGives401() throws Exception {
        get(ME, null).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").exists());
        get(ME, "garbage").andExpect(status().isUnauthorized());
        get(ME, aliceToken + "x").andExpect(status().isUnauthorized());
    }

    @Test
    void invalidTokenDoesNotBlockLogin() throws Exception {
        post("/auth/login", "garbage", "{\"username\":\"alice\",\"password\":\"" + PASSWORD + "\"}")
                .andExpect(status().isOk());
    }

    @Test
    void refreshTokenWorksOnceAndReuseEndsAllSessions() throws Exception {
        ResultActions login = login("alice", PASSWORD);
        String first = read(login, "$.refreshToken");
        ResultActions refreshed = post("/auth/refresh", null, refreshBody(first)).andExpect(status().isOk());
        String newAccess = read(refreshed, "$.token");
        String second = read(refreshed, "$.refreshToken");
        get(ME, newAccess).andExpect(status().isOk());

        post("/auth/refresh", null, refreshBody(first)).andExpect(status().isUnauthorized());
        post("/auth/refresh", null, refreshBody(second)).andExpect(status().isUnauthorized());
        get(ME, newAccess).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshTokenIsNotStoredInPlainText() throws Exception {
        String token = read(login("alice", PASSWORD), "$.refreshToken");
        assertThat(jdbc.queryForObject("select token_hash from refresh_token", String.class))
                .hasSize(64).isNotEqualTo(token);
    }

    @Test
    void expiredRefreshTokenIsRejected() throws Exception {
        String token = read(login("alice", PASSWORD), "$.refreshToken");
        jdbc.update("update refresh_token set expires_at = now() - interval '1 second'");
        post("/auth/refresh", null, refreshBody(token)).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutEndsTheRefreshToken() throws Exception {
        String token = read(login("alice", PASSWORD), "$.refreshToken");
        post("/auth/logout", null, refreshBody(token)).andExpect(status().isNoContent());
        post("/auth/refresh", null, refreshBody(token)).andExpect(status().isUnauthorized());
    }

    @Test
    void changingPasswordEndsOldSessions() throws Exception {
        String refresh = read(login("alice", PASSWORD), "$.refreshToken");
        String path = "/api/v1/users/user/change-password";
        post(path, aliceToken, "{\"currentPassword\":\"wrong\",\"newPassword\":\"newsecret1\"}")
                .andExpect(status().isBadRequest());
        post(path, aliceToken, "{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"newsecret1\"}")
                .andExpect(status().isNoContent());
        get(ME, aliceToken).andExpect(status().isUnauthorized());
        post("/auth/refresh", null, refreshBody(refresh)).andExpect(status().isUnauthorized());
        login("alice", PASSWORD).andExpect(status().isUnauthorized());
        login("alice", "newsecret1").andExpect(status().isOk());
    }

    @Test
    void onlyConfiguredOriginsMayCallFromABrowser() throws Exception {
        mockMvc.perform(options("/auth/login").header("Origin", "https://app.example.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://app.example.com"));
        mockMvc.perform(options("/auth/login").header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void everyResponseHasARequestIdAndMalformedInputIsNotAServerError() throws Exception {
        call(HttpMethod.POST, "/auth/login", null, "{not json").andExpect(status().isBadRequest())
                .andExpect(header().exists("X-Request-Id"));
        get("/actuator/health", null).andExpect(status().isOk());
        get("/api/v1/unknown", aliceToken).andExpect(status().isNotFound());
        get("/api/v1/movies/movie/abc", aliceToken).andExpect(status().isBadRequest());
    }
}
