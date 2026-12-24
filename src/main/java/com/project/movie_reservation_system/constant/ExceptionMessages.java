package com.project.movie_reservation_system.constant;

public interface ExceptionMessages {
    String USER_EXISTS = "Username or email already taken";
    String USER_NOT_FOUND = "User not found";
    String INVALID_CREDENTIALS = "Invalid username or password, or the account is temporarily locked";
    String INVALID_REFRESH_TOKEN = "Refresh token is invalid or expired";
    String CURRENT_PASSWORD_WRONG = "Current password is incorrect";
    String SUPER_ADMIN_PROTECTED = "A super admin account cannot be changed through the API";
    String MOVIE_NOT_FOUND = "Movie not found";
    String MOVIE_HAS_SHOWS = "Movie still has shows, delete them first";
    String THEATER_NOT_FOUND = "Theater not found";
    String THEATER_HAS_SHOWS = "Theater still has shows, delete them first";
    String SHOW_NOT_FOUND = "Show not found";
    String SHOW_HAS_RESERVATIONS = "Show already has reservations";
    String SHOW_OVERLAPS = "Theater already has a show at that time";
    String SHOW_TIME_INVALID = "Show must start in the future and end after it starts";
    String RESERVATION_NOT_FOUND = "Reservation not found";
    String RESERVATION_ALREADY_CANCELED = "Reservation is already canceled";
    String AMOUNT_NOT_MATCH = "Paying amount is not matching with the amount to be paid";
    String SEAT_NOT_FOUND = "One or more seats do not belong to this show";
    String SEAT_ALREADY_BOOKED = "Seats are already booked";
    String SEAT_LOCK_ACQUIRED = "Seat is getting booked by another user";
    String SHOW_STARTED_EXCEPTION = "Show is already started";
}
