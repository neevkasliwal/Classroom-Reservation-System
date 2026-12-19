package com.classroomreservation.model;

/**
 * Child class representing a Class Representative (CR) user.
 * CRs can add classes and make/view reservations, but CANNOT cancel scheduled classes
 * or modify/cancel existing reservations.
 */
public class ClassRepresentative extends User {

    public ClassRepresentative(int userId, String name, String username, String passwordHash) {
        super(userId, name, username, passwordHash, ROLE_CR);
    }

    @Override
    public boolean canCancelClass() {
        return false;
    }

    @Override
    public boolean canManageReservations() {
        return false;
    }

    @Override
    public String getRoleDisplayName() {
        return "Class Representative (CR)";
    }
}
