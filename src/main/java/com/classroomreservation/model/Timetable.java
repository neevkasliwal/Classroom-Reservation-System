package com.classroomreservation.model;

import java.time.LocalTime;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;

/**
 * Model class representing a recurring weekly timetable entry for a classroom.
 */
public class Timetable {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_CANCELLED = "CANCELLED";

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    private int timetableId;
    private int classroomId;
    private String classroomName;
    private String subjectName;
    private String dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private String facultyName;
    private String sectionInfo;
    private String status;
    private Integer createdBy;
    private Integer cancelledBy;
    private Timestamp cancelledAt;

    public Timetable(int timetableId, int classroomId, String classroomName, String subjectName,
                     String dayOfWeek, LocalTime startTime, LocalTime endTime,
                     String facultyName, String sectionInfo, String status,
                     Integer createdBy, Integer cancelledBy, Timestamp cancelledAt) {
        this.timetableId = timetableId;
        this.classroomId = classroomId;
        this.classroomName = classroomName;
        this.subjectName = subjectName;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.facultyName = facultyName;
        this.sectionInfo = sectionInfo;
        this.status = status;
        this.createdBy = createdBy;
        this.cancelledBy = cancelledBy;
        this.cancelledAt = cancelledAt;
    }

    public Timetable(int classroomId, String subjectName, String dayOfWeek,
                     LocalTime startTime, LocalTime endTime,
                     String facultyName, String sectionInfo, int createdBy) {
        this(0, classroomId, null, subjectName, dayOfWeek, startTime, endTime,
                facultyName, sectionInfo, STATUS_ACTIVE, createdBy, null, null);
    }

    public boolean isCancelled() {
        return STATUS_CANCELLED.equalsIgnoreCase(status);
    }

    public String getTimeRangeFormatted() {
        if (startTime == null || endTime == null) {
            return "";
        }
        return startTime.format(TIME_FMT) + " - " + endTime.format(TIME_FMT);
    }

    public int getTimetableId() {
        return timetableId;
    }

    public void setTimetableId(int timetableId) {
        this.timetableId = timetableId;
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

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public String getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(String dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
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

    public String getFacultyName() {
        return facultyName;
    }

    public void setFacultyName(String facultyName) {
        this.facultyName = facultyName;
    }

    public String getSectionInfo() {
        return sectionInfo;
    }

    public void setSectionInfo(String sectionInfo) {
        this.sectionInfo = sectionInfo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Integer createdBy) {
        this.createdBy = createdBy;
    }

    public Integer getCancelledBy() {
        return cancelledBy;
    }

    public void setCancelledBy(Integer cancelledBy) {
        this.cancelledBy = cancelledBy;
    }

    public Timestamp getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(Timestamp cancelledAt) {
        this.cancelledAt = cancelledAt;
    }
}
