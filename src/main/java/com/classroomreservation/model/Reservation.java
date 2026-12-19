package com.classroomreservation.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;

/**
 * Model class representing a classroom reservation record.
 */
public class Reservation {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_CANCELLED = "CANCELLED";

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    private int reservationId;
    private int classroomId;
    private String classroomName;
    private int userId;
    private String userName;
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String purpose;
    private String description;
    private String status;
    private Timestamp createdAt;

    public Reservation(int reservationId, int classroomId, String classroomName,
                       int userId, String userName, LocalDate reservationDate,
                       LocalTime startTime, LocalTime endTime, String purpose,
                       String description, String status, Timestamp createdAt) {
        this.reservationId = reservationId;
        this.classroomId = classroomId;
        this.classroomName = classroomName;
        this.userId = userId;
        this.userName = userName;
        this.reservationDate = reservationDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.purpose = purpose;
        this.description = description;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Reservation(int classroomId, int userId, String userName, LocalDate reservationDate,
                       LocalTime startTime, LocalTime endTime, String purpose, String description) {
        this(0, classroomId, null, userId, userName, reservationDate, startTime, endTime,
                purpose, description, STATUS_ACTIVE, null);
    }

    public String getStartTimeFormatted() {
        return startTime == null ? "" : startTime.format(TIME_FMT);
    }

    public String getEndTimeFormatted() {
        return endTime == null ? "" : endTime.format(TIME_FMT);
    }

    public int getReservationId() {
        return reservationId;
    }

    public void setReservationId(int reservationId) {
        this.reservationId = reservationId;
    }

    public int getClassroomId() {
        return classroomId;
    }

    public void setClassroomId(int classroomId) {
        this.classroomId = classroomId;
    }

    public String getClassroomName() {
        return classroomName;
    }

    public void setClassroomName(String classroomName) {
        this.classroomName = classroomName;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public LocalDate getReservationDate() {
        return reservationDate;
    }

    public void setReservationDate(LocalDate reservationDate) {
        this.reservationDate = reservationDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
