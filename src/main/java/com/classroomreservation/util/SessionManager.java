package com.classroomreservation.util;

import com.classroomreservation.model.Classroom;
import com.classroomreservation.model.User;

import java.time.LocalDate;

/**
 * Simple singleton-style session holder storing the currently logged-in user
 * and optional selected classroom/date when navigating between screens.
 */
public final class SessionManager {

    private static User currentUser;
    private static Classroom selectedClassroom;
    private static LocalDate selectedDate;

    private SessionManager() {
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static Classroom getSelectedClassroom() {
        return selectedClassroom;
    }

    public static void setSelectedClassroom(Classroom classroom) {
        selectedClassroom = classroom;
    }

    public static LocalDate getSelectedDate() {
        return selectedDate;
    }

    public static void setSelectedDate(LocalDate date) {
        selectedDate = date;
    }

    public static void clearSession() {
        currentUser = null;
        selectedClassroom = null;
        selectedDate = null;
    }
}
