package com.project.movie_reservation_system.exception;

import org.springframework.http.HttpStatus;

public class InvalidTokenException extends CustomException {
    public InvalidTokenException(String message, HttpStatus httpStatus) {
        super(message, httpStatus);
    }
}
