package com.project.movie_reservation_system.dto;

public record AuthResponseDto(String token, String refreshToken, String tokenType, long expiresIn) {
    @Override
    public String toString() {
        return "AuthResponseDto[hidden]";
    }
}
