package com.classroomreservation.controller;

import com.classroomreservation.exception.ReservationException;
import com.classroomreservation.exception.UnauthorizedOperationException;
import com.classroomreservation.model.Classroom;
import com.classroomreservation.service.TimetableService;
import com.classroomreservation.util.AlertUtil;
import com.classroomreservation.util.SessionManager;
import com.classroomreservation.util.ValidationUtil;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.time.LocalTime;
import java.util.List;

/**
 * Controller for the Add Class screen (accessible to both Teachers and CRs).
 */
public class AddClassController {

    @FXML private ComboBox<Classroom> classroomCombo;
    @FXML private ComboBox<String> dayCombo;
    @FXML private TextField subjectField;
    @FXML private ComboBox<String> startTimeCombo;
    @FXML private ComboBox<String> endTimeCombo;
    @FXML private TextField facultyField;
    @FXML private TextField sectionField;
    @FXML private Label statusLabel;

    private final TimetableService timetableService = new TimetableService();

    @FXML
    public void initialize() {
        dayCombo.getItems().setAll(ValidationUtil.DAYS_OF_WEEK);
        startTimeCombo.getItems().setAll(ValidationUtil.COMMON_TIME_SLOTS);
        endTimeCombo.getItems().setAll(ValidationUtil.COMMON_TIME_SLOTS);

        try {
            List<Classroom> classrooms = timetableService.getAllClassroomsWithStatus();
            classroomCombo.getItems().setAll(classrooms);
            if (!classrooms.isEmpty()) {
                classroomCombo.setValue(classrooms.get(0));
            }
        } catch (ReservationException e) {
            AlertUtil.showError("Database Error", e.getMessage());
        }
        dayCombo.setValue("Wednesday");
        startTimeCombo.setValue("14:55");
        endTimeCombo.setValue("15:50");
    }

    @FXML
    private void handleAddClass() {
        try {
            Classroom room = classroomCombo.getValue();
            if (room == null) {
                throw new ReservationException("Please select a classroom.");
            }
            String day = dayCombo.getValue();
            String subject = subjectField.getText();
            LocalTime start = ValidationUtil.parseTime(startTimeCombo.getEditor().getText(), "Starting time");
            LocalTime end = ValidationUtil.parseTime(endTimeCombo.getEditor().getText(), "Ending time");
            String faculty = facultyField.getText();
            String section = sectionField.getText();

            int newId = timetableService.addClass(
                    SessionManager.getCurrentUser(),
                    room.getClassroomId(),
                    subject,
                    day,
                    start,
                    end,
                    faculty,
                    section
            );

            String msg = "Class \"" + subject.trim() + "\" added to " + room.getClassroomName()
                    + " on " + day + " (" + ValidationUtil.formatTime(start) + " - "
                    + ValidationUtil.formatTime(end) + "). Timetable ID: #" + newId;
            showStatus(msg, true);
            AlertUtil.showInfo("Class Added", msg);
            subjectField.clear();
            facultyField.clear();
            sectionField.clear();
        } catch (UnauthorizedOperationException | ReservationException e) {
            showStatus(e.getMessage(), false);
            AlertUtil.showError("Cannot Add Class", e.getMessage());
        }
    }

    @FXML
    private void handleClear() {
        subjectField.clear();
        facultyField.clear();
        sectionField.clear();
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);
    }

    private void showStatus(String message, boolean success) {
        statusLabel.setText(message);
        statusLabel.getStyleClass().setAll(success ? "banner-success" : "banner-error");
        statusLabel.setVisible(true);
        statusLabel.setManaged(true);
    }
}
