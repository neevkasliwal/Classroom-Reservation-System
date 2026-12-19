package com.classroomreservation.controller;

import com.classroomreservation.exception.ReservationException;
import com.classroomreservation.model.Classroom;
import com.classroomreservation.service.ReservationService;
import com.classroomreservation.service.ReservationServiceImpl;
import com.classroomreservation.service.TimetableService;
import com.classroomreservation.util.AlertUtil;
import com.classroomreservation.util.SessionManager;
import com.classroomreservation.util.ValidationUtil;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Displays the five classroom cards fetched from MySQL along with
 * a quick availability checker.
 */
public class ClassroomController {

    @FXML private ComboBox<Classroom> checkClassroomCombo;
    @FXML private DatePicker checkDatePicker;
    @FXML private ComboBox<String> checkStartCombo;
    @FXML private ComboBox<String> checkEndCombo;
    @FXML private Label availabilityResultLabel;
    @FXML private FlowPane cardsPane;

    private final TimetableService timetableService = new TimetableService();
    private final ReservationService reservationService = new ReservationServiceImpl();

    @FXML
    public void initialize() {
        checkDatePicker.setValue(LocalDate.now());
        checkStartCombo.getItems().setAll(ValidationUtil.COMMON_TIME_SLOTS);
        checkEndCombo.getItems().setAll(ValidationUtil.COMMON_TIME_SLOTS);
        checkStartCombo.setValue("11:15");
        checkEndCombo.setValue("12:10");
        loadClassrooms();
    }

    @FXML
    private void handleRefresh() {
        loadClassrooms();
    }

    private void loadClassrooms() {
        try {
            List<Classroom> classrooms = timetableService.getAllClassroomsWithStatus();
            checkClassroomCombo.getItems().setAll(classrooms);
            if (!classrooms.isEmpty() && checkClassroomCombo.getValue() == null) {
                checkClassroomCombo.setValue(classrooms.get(0));
            }

            cardsPane.getChildren().clear();
            for (Classroom room : classrooms) {
                cardsPane.getChildren().add(buildClassroomCard(room));
            }
        } catch (ReservationException e) {
            AlertUtil.showError("Database Error", e.getMessage());
        }
    }

    private VBox buildClassroomCard(Classroom room) {
        VBox card = new VBox(12);
        card.setPrefWidth(295);
        card.getStyleClass().add("classroom-card");

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label(room.getClassroomName());
        title.getStyleClass().add("classroom-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label badge = new Label();
        switch (room.getCurrentStatus()) {
            case "OCCUPIED" -> {
                card.getStyleClass().add("classroom-card-occupied");
                badge.setText("● Occupied");
                badge.getStyleClass().add("badge-occupied");
            }
            case "UPCOMING" -> {
                card.getStyleClass().add("classroom-card-upcoming");
                badge.setText("● Upcoming");
                badge.getStyleClass().add("badge-upcoming");
            }
            default -> {
                card.getStyleClass().add("classroom-card-available");
                badge.setText("● Available");
                badge.getStyleClass().add("badge-available");
            }
        }
        header.getChildren().addAll(title, spacer, badge);

        VBox meta = new VBox(5);
        Label statusText = new Label("Status: " + room.getStatusDetail());
        statusText.setWrapText(true);
        statusText.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #334155;");

        Label classCount = new Label("Scheduled Weekly Classes: " + room.getScheduledClassCount());
        classCount.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #475569;");

        Label capacity = new Label("Seating Capacity: " + room.getCapacity() + " students");
        capacity.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #64748B;");
        meta.getChildren().addAll(statusText, classCount, capacity);

        HBox actions = new HBox(10);
        Button viewTimetableBtn = new Button("View Timetable");
        viewTimetableBtn.getStyleClass().add("btn-primary");
        viewTimetableBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(viewTimetableBtn, Priority.ALWAYS);
        viewTimetableBtn.setOnAction(e -> {
            SessionManager.setSelectedClassroom(room);
            SessionManager.setSelectedDate(checkDatePicker.getValue());
            DashboardController.getInstance().showTimetable();
        });

        Button reserveBtn = new Button("Reserve");
        reserveBtn.getStyleClass().add("btn-secondary");
        reserveBtn.setOnAction(e -> {
            SessionManager.setSelectedClassroom(room);
            DashboardController.getInstance().showMakeReservation();
        });
        actions.getChildren().addAll(viewTimetableBtn, reserveBtn);

        card.getChildren().addAll(header, meta, actions);
        return card;
    }

    @FXML
    private void handleCheckAvailability() {
        try {
            Classroom room = checkClassroomCombo.getValue();
            if (room == null) {
                throw new ReservationException("Please select a classroom.");
            }
            LocalDate date = checkDatePicker.getValue();
            LocalTime start = ValidationUtil.parseTime(checkStartCombo.getEditor().getText(), "Start time");
            LocalTime end = ValidationUtil.parseTime(checkEndCombo.getEditor().getText(), "End time");

            String message = reservationService.checkAvailabilityMessage(room.getClassroomId(), date, start, end);
            boolean available = message.startsWith("Available!");
            showResult(room.getClassroomName() + " (" + date + "): " + message, available);
        } catch (ReservationException e) {
            showResult(e.getMessage(), false);
        }
    }

    private void showResult(String text, boolean success) {
        availabilityResultLabel.setText(text);
        availabilityResultLabel.getStyleClass().setAll(success ? "banner-success" : "banner-error");
        availabilityResultLabel.setVisible(true);
        availabilityResultLabel.setManaged(true);
    }
}
