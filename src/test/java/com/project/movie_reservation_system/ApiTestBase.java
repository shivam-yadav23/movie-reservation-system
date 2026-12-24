package com.project.movie_reservation_system;

import com.project.movie_reservation_system.entity.User;
import com.project.movie_reservation_system.enums.Role;
import com.project.movie_reservation_system.repository.UserRepository;
import com.project.movie_reservation_system.service.JwtService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiTestBase {

    static final String PASSWORD = "password1";
    private static String passwordHash;

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtService jwtService;

    User alice;
    User bob;
    String aliceToken;
    String bobToken;
    String adminToken;
    String superAdminToken;

    @BeforeEach
    void resetData() {
        String database = jdbc.queryForObject("select current_database()", String.class);
        if (database == null || !database.endsWith("_test")) {
            throw new IllegalStateException("Refusing to empty '" + database + "': its name must end in _test");
        }
        jdbc.execute("truncate refresh_token, reservation_seats_reserved, reservation, seat, show, movie, theater, users");
        if (passwordHash == null) {
            passwordHash = passwordEncoder.encode(PASSWORD);
        }
        alice = createUser("alice", Role.USER);
        bob = createUser("bob", Role.USER);
        aliceToken = jwtService.generateToken(alice);
        bobToken = jwtService.generateToken(bob);
        adminToken = jwtService.generateToken(createUser("admin", Role.ADMIN));
        superAdminToken = jwtService.generateToken(createUser("super_user", Role.SUPER_ADMIN));
    }

    User createUser(String username, Role role) {
        return userRepository.save(User.builder().username(username).email(username + "@example.com")
                .firstName(username).password(passwordHash).role(role).build());
    }

    ResultActions call(HttpMethod method, String path, String token, String body) throws Exception {
        MockHttpServletRequestBuilder request = request(method, path);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    ResultActions get(String path, String token) throws Exception {
        return call(HttpMethod.GET, path, token, null);
    }

    ResultActions post(String path, String token, String body) throws Exception {
        return call(HttpMethod.POST, path, token, body);
    }

    static <T> T read(ResultActions result, String jsonPath) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), jsonPath);
    }

    long createMovie(String name, String genres) throws Exception {
        ResultActions result = post("/api/v1/movies/create", adminToken, """
                {"movieName":"%s","genre":[%s],"movieLength":120,"movieLanguage":"Hindi","releaseDate":"2026-01-01"}
                """.formatted(name, genres)).andExpect(status().isCreated());
        return ApiTestBase.<Integer>read(result, "$.data.id");
    }

    long createTheater(String name) throws Exception {
        ResultActions result = post("/api/v1/theaters/theater/create", adminToken, """
                {"name":"%s","location":"Delhi"}""".formatted(name)).andExpect(status().isCreated());
        return ApiTestBase.<Integer>read(result, "$.data.id");
    }

    static String showJson(long movieId, long theaterId, LocalDateTime start) {
        return """
                {"movieId":%d,"theaterId":%d,"startTime":"%s","endTime":"%s",
                 "seats":[{"seatCount":5,"seatPrice":100.10,"area":"GOLD"}]}
                """.formatted(movieId, theaterId, start, start.plusHours(2));
    }

    record CreatedShow(long id, List<Integer> seatIds) {
    }

    CreatedShow createShow(long movieId, long theaterId, LocalDateTime start) throws Exception {
        ResultActions result = post("/api/v1/shows/show/create", adminToken, showJson(movieId, theaterId, start))
                .andExpect(status().isCreated());
        return new CreatedShow(ApiTestBase.<Integer>read(result, "$.data.id"), read(result, "$.data.seats[*].id"));
    }

    static LocalDateTime inDays(int days) {
        return LocalDateTime.now().plusDays(days).withHour(18).withMinute(0).withSecond(0).withNano(0);
    }
}
