package com.project.movie_reservation_system.service;

import com.project.movie_reservation_system.config.SecurityProperties;
import com.project.movie_reservation_system.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private static final String VERSION_CLAIM = "ver";

    private final SecretKey secretKey;
    private final JwtParser parser;
    private final String issuer;
    private final Duration timeToLive;
    private final Clock clock;

    public JwtService(SecurityProperties properties, Clock clock) {
        this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.jwt().secret()));
        this.issuer = properties.jwt().issuer();
        this.timeToLive = properties.jwt().accessTokenTtl();
        this.clock = clock;
        this.parser = Jwts.parser()
                .verifyWith(secretKey)
                .requireIssuer(issuer)
                .clock(() -> Date.from(clock.instant()))
                .build();
    }

    public String generateToken(User user) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(Long.toString(user.getId()))
                .issuer(issuer)
                .claim(VERSION_CLAIM, user.getTokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(timeToLive)))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    public Optional<ParsedToken> parse(String token) {
        try {
            Claims claims = parser.parseSignedClaims(token).getPayload();
            Integer version = claims.get(VERSION_CLAIM, Integer.class);
            return version == null
                    ? Optional.empty()
                    : Optional.of(new ParsedToken(Long.parseLong(claims.getSubject()), version));
        } catch (JwtException | IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public long expiresInSeconds() {
        return timeToLive.toSeconds();
    }

    public record ParsedToken(long userId, int version) {
    }
}
