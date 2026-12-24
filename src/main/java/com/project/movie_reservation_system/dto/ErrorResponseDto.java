package com.project.movie_reservation_system.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponseDto(
        Instant timestamp, int status, String error, String message, String path, Map<String, String> fieldErrors
) {
    public static ErrorResponseDto of(HttpStatus status, String message, String path) {
        return of(status, message, path, null);
    }

    public static ErrorResponseDto of(HttpStatus status, String message, String path, Map<String, String> fieldErrors) {
        return new ErrorResponseDto(Instant.now(), status.value(), status.getReasonPhrase(), message, path, fieldErrors);
    }
}
