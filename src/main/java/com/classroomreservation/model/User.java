package com.classroomreservation.model;

/**
 * Abstract parent class representing a system user.
 * Demonstrates Abstraction, Encapsulation, and Polymorphism.
 */
public abstract class User {

    public static final String ROLE_TEACHER = "TEACHER";
    public static final String ROLE_CR = "CR";

    private int userId;
    private String name;
    private String username;
    private String passwordHash;
    private final String role;

    public User(int userId, String name, String username, String passwordHash, String role) {
        this.userId = userId;
        this.name = name;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    /**
     * Polymorphic method determining whether this user can cancel scheduled classes.
     */
    public abstract boolean canCancelClass();

    /**
     * Polymorphic method determining whether this user can update or cancel reservations.
     */
    public abstract boolean canManageReservations();

    /**
     * Polymorphic method returning a human-readable role title.
     */
    public abstract String getRoleDisplayName();

    public boolean canAddClass() {
        return true; // Both Teachers and Class Representatives can add classes
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getRole() {
        return role;
    }

    @Override
    public String toString() {
        return name + " (" + getRoleDisplayName() + ")";
    }
}
