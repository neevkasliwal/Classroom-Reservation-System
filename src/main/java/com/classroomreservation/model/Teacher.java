package com.classroomreservation.model;

/**
 * Child class representing a Teacher user.
 * Teachers can both add and cancel scheduled classes, and manage reservations.
 */
public class Teacher extends User {

    public Teacher(int userId, String name, String username, String passwordHash) {
        super(userId, name, username, passwordHash, ROLE_TEACHER);
    }

    @Override
    public boolean canCancelClass() {
        return true;
    }

    @Override
    public boolean canManageReservations() {
        return true;
    }

    @Override
    public String getRoleDisplayName() {
        return "Teacher";
    }
}
