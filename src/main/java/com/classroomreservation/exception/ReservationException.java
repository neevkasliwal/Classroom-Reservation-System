package com.classroomreservation.exception;

/**
 * Custom exception for classroom reservation and timetable conflicts
 * or invalid reservation input.
 */
public class ReservationException extends Exception {

    public ReservationException(String message) {
        super(message);
    }

    public ReservationException(String message, Throwable cause) {
        super(message, cause);
    }
}
