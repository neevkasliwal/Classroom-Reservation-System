package com.classroomreservation.exception;

/**
 * Custom exception thrown when a user attempts an operation they are
 * not authorized to perform (for example, a CR trying to cancel a class).
 */
public class UnauthorizedOperationException extends Exception {

    public static final String DEFAULT_CANCEL_CLASS_MESSAGE =
            "Access Denied: Only teachers are authorized to cancel scheduled classes.";

    public UnauthorizedOperationException(String message) {
        super(message);
    }
}
