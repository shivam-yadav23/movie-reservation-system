package com.project.movie_reservation_system.exception;

import org.springframework.http.HttpStatus;

public class InvalidCredentialsException extends CustomException {
    public InvalidCredentialsException(String message, HttpStatus httpStatus) {
        super(message, httpStatus);
    }
}
