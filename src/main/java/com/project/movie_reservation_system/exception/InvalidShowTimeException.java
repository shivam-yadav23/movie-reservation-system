package com.project.movie_reservation_system.exception;

import org.springframework.http.HttpStatus;

public class InvalidShowTimeException extends CustomException {
    public InvalidShowTimeException(String message, HttpStatus httpStatus) {
        super(message, httpStatus);
    }
}
