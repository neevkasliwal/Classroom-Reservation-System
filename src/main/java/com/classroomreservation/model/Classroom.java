package com.classroomreservation.model;

/**
 * Model class representing a college classroom.
 */
public class Classroom {

    private int classroomId;
    private String classroomName;
    private int capacity;
    private int scheduledClassCount;
    private String currentStatus; // AVAILABLE, OCCUPIED, UPCOMING
    private String statusDetail;

    public Classroom(int classroomId, String classroomName, int capacity) {
        this.classroomId = classroomId;
        this.classroomName = classroomName;
        this.capacity = capacity;
        this.currentStatus = "AVAILABLE";
        this.statusDetail = "Free right now";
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

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public int getScheduledClassCount() {
        return scheduledClassCount;
    }

    public void setScheduledClassCount(int scheduledClassCount) {
        this.scheduledClassCount = scheduledClassCount;
    }

    public String getCurrentStatus() {
        return currentStatus;
    }

    public void setCurrentStatus(String currentStatus) {
        this.currentStatus = currentStatus;
    }

    public String getStatusDetail() {
        return statusDetail;
    }

    public void setStatusDetail(String statusDetail) {
        this.statusDetail = statusDetail;
    }

    @Override
    public String toString() {
        return classroomName;
    }
}
