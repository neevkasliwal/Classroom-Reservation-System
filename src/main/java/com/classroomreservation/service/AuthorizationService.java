package com.classroomreservation.service;

import com.classroomreservation.exception.UnauthorizedOperationException;
import com.classroomreservation.model.User;

/**
 * Enforces role-based authorization rules in the business logic layer.
 * Uses polymorphic methods on User (Teacher vs ClassRepresentative).
 */
public class AuthorizationService {

    public void requireAuthenticated(User user) throws UnauthorizedOperationException {
        if (user == null) {
            throw new UnauthorizedOperationException("Access Denied: You must be logged in to perform this action.");
        }
    }

    public void requireCanCancelClass(User user) throws UnauthorizedOperationException {
        requireAuthenticated(user);
        if (!user.canCancelClass()) {
            throw new UnauthorizedOperationException(
                    UnauthorizedOperationException.DEFAULT_CANCEL_CLASS_MESSAGE
            );
        }
    }

    public void requireCanManageReservations(User user) throws UnauthorizedOperationException {
        requireAuthenticated(user);
        if (!user.canManageReservations()) {
            throw new UnauthorizedOperationException(
                    "Access Denied: Only teachers are authorized to modify or cancel reservations."
            );
        }
    }

    public void requireCanAddClass(User user) throws UnauthorizedOperationException {
        requireAuthenticated(user);
        if (!user.canAddClass()) {
            throw new UnauthorizedOperationException("Access Denied: You are not authorized to add classes.");
        }
    }
}
