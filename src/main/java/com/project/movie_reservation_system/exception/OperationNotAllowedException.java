package com.project.movie_reservation_system.exception;

import org.springframework.http.HttpStatus;

public class OperationNotAllowedException extends CustomException {
    public OperationNotAllowedException(String message, HttpStatus httpStatus) {
        super(message, httpStatus);
    }
}
