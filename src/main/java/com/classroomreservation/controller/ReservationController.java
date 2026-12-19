package com.classroomreservation.controller;

import com.classroomreservation.exception.ReservationException;
import com.classroomreservation.exception.UnauthorizedOperationException;
import com.classroomreservation.model.Classroom;
import com.classroomreservation.model.User;
import com.classroomreservation.service.ReservationService;
import com.classroomreservation.service.ReservationServiceImpl;
import com.classroomreservation.service.TimetableService;
import com.classroomreservation.util.AlertUtil;
import com.classroomreservation.util.SessionManager;
import com.classroomreservation.util.ValidationUtil;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Controller for creating a new classroom reservation.
 */
public class ReservationController {

    @FXML private TextField userNameField;
    @FXML private ComboBox<Classroom> classroomCombo;
    @FXML private DatePicker datePicker;
    @FXML private TextField purposeField;
    @FXML private ComboBox<String> startTimeCombo;
    @FXML private ComboBox<String> endTimeCombo;
    @FXML private TextArea descriptionArea;
    @FXML private Label statusLabel;

    private final TimetableService timetableService = new TimetableService();
    private final ReservationService reservationService = new ReservationServiceImpl();

    @FXML
    public void initialize() {
        User currentUser = SessionManager.getCurrentUser();
        if (currentUser != null) {
            userNameField.setText(currentUser.getName());
        }

        datePicker.setValue(LocalDate.now().plusDays(1));
        startTimeCombo.getItems().setAll(ValidationUtil.COMMON_TIME_SLOTS);
        endTimeCombo.getItems().setAll(ValidationUtil.COMMON_TIME_SLOTS);
        startTimeCombo.setValue("14:55");
        endTimeCombo.setValue("15:50");

        try {
            List<Classroom> classrooms = timetableService.getAllClassroomsWithStatus();
            classroomCombo.getItems().setAll(classrooms);

            Classroom preferred = SessionManager.getSelectedClassroom();
            if (preferred != null) {
                for (Classroom c : classrooms) {
                    if (c.getClassroomId() == preferred.getClassroomId()) {
                        classroomCombo.setValue(c);
                        break;
                    }
                }
            }
            if (classroomCombo.getValue() == null && !classrooms.isEmpty()) {
                classroomCombo.setValue(classrooms.get(0));
            }
        } catch (ReservationException e) {
            AlertUtil.showError("Database Error", e.getMessage());
        }
    }

    @FXML
    private void handleCheckAvailability() {
        try {
            Classroom room = classroomCombo.getValue();
            if (room == null) {
                throw new ReservationException("Please select a classroom.");
            }
            LocalDate date = datePicker.getValue();
            LocalTime start = ValidationUtil.parseTime(startTimeCombo.getEditor().getText(), "Start time");
            LocalTime end = ValidationUtil.parseTime(endTimeCombo.getEditor().getText(), "End time");

            String message = reservationService.checkAvailabilityMessage(room.getClassroomId(), date, start, end);
            boolean available = message.startsWith("Available!");
            showStatus(room.getClassroomName() + " on " + date + ": " + message, available);
        } catch (ReservationException e) {
            showStatus(e.getMessage(), false);
        }
    }

    @FXML
    private void handleSubmit() {
        try {
            Classroom room = classroomCombo.getValue();
            if (room == null) {
                throw new ReservationException("Please select a classroom.");
            }
            String userName = userNameField.getText();
            LocalDate date = datePicker.getValue();
            LocalTime start = ValidationUtil.parseTime(startTimeCombo.getEditor().getText(), "Start time");
            LocalTime end = ValidationUtil.parseTime(endTimeCombo.getEditor().getText(), "End time");
            String purpose = purposeField.getText();
            String description = descriptionArea.getText();

            int reservationId = reservationService.createReservation(
                    SessionManager.getCurrentUser(),
                    userName,
                    room.getClassroomId(),
                    date,
                    start,
                    end,
                    purpose,
                    description
            );

            SessionManager.setSelectedClassroom(room);
            SessionManager.setSelectedDate(date);

            String successMsg = "Reservation confirmed! Reservation ID: #" + reservationId
                    + "\nClassroom: " + room.getClassroomName()
                    + " | Date: " + date
                    + " | Time: " + ValidationUtil.formatTime(start) + " - " + ValidationUtil.formatTime(end);
            showStatus(successMsg, true);
            AlertUtil.showInfo("Reservation Approved", successMsg);
            purposeField.clear();
            descriptionArea.clear();
        } catch (UnauthorizedOperationException | ReservationException e) {
            showStatus(e.getMessage(), false);
            AlertUtil.showError("Reservation Rejected", e.getMessage());
        }
    }

    @FXML
    private void handleClear() {
        purposeField.clear();
        descriptionArea.clear();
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
