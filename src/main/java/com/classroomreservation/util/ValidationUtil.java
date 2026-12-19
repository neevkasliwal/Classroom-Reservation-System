package com.classroomreservation.util;

import com.classroomreservation.exception.ReservationException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Utility class for input validation, time parsing, and interval-overlap checking.
 */
public final class ValidationUtil {

    public static final List<String> DAYS_OF_WEEK = List.of(
            "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    );

    public static final List<String> COMMON_TIME_SLOTS = List.of(
            "08:00", "08:55", "09:50", "10:20", "10:45",
            "11:15", "12:10", "13:05", "14:00", "14:55", "15:50", "16:45"
    );

    private static final DateTimeFormatter TIME_24H = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter TIME_12H = DateTimeFormatter.ofPattern("hh:mm a");

    private ValidationUtil() {
    }

    public static void requireNonEmpty(String value, String fieldName) throws ReservationException {
        if (value == null || value.trim().isEmpty()) {
            throw new ReservationException(fieldName + " is required.");
        }
    }

    public static LocalTime parseTime(String text, String fieldName) throws ReservationException {
        requireNonEmpty(text, fieldName);
        String trimmed = text.trim().toUpperCase();
        try {
            if (trimmed.contains("AM") || trimmed.contains("PM")) {
                return LocalTime.parse(trimmed, TIME_12H);
            }
            // Handle single-digit hour like "9:00"
            if (trimmed.matches("^\\d:\\d{2}$")) {
                trimmed = "0" + trimmed;
            }
            return LocalTime.parse(trimmed, TIME_24H);
        } catch (DateTimeParseException e) {
            throw new ReservationException(fieldName + " must be in HH:mm (e.g. 09:30 or 14:00) format.");
        }
    }

    public static void validateTimeRange(LocalTime startTime, LocalTime endTime) throws ReservationException {
        if (startTime == null || endTime == null) {
            throw new ReservationException("Start time and end time are required.");
        }
        if (!endTime.isAfter(startTime)) {
            throw new ReservationException("Ending time must be later than starting time.");
        }
    }

    public static String toDayName(LocalDate date) throws ReservationException {
        if (date == null) {
            throw new ReservationException("Reservation date is required.");
        }
        DayOfWeek day = date.getDayOfWeek();
        String name = day.name();
        return name.substring(0, 1).toUpperCase() + name.substring(1).toLowerCase();
    }

    public static String formatTime(LocalTime time) {
        return time == null ? "" : time.format(TIME_12H);
    }

    /**
     * Checks whether two time intervals overlap using:
     * existing_start < new_end AND existing_end > new_start
     */
    public static boolean isOverlapping(LocalTime existingStart, LocalTime existingEnd,
                                        LocalTime newStart, LocalTime newEnd) {
        return existingStart.isBefore(newEnd) && existingEnd.isAfter(newStart);
    }
}
