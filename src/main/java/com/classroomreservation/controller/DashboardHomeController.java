package com.classroomreservation.controller;

import com.classroomreservation.exception.ReservationException;
import com.classroomreservation.model.Classroom;
import com.classroomreservation.service.ReservationService;
import com.classroomreservation.service.ReservationServiceImpl;
import com.classroomreservation.service.TimetableService;
import com.classroomreservation.util.AlertUtil;
import com.classroomreservation.util.SessionManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller for the Dashboard home overview screen with live statistics.
 */
public class DashboardHomeController {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy • hh:mm a");

    @FXML private Label totalClassroomsLabel;
    @FXML private Label availableClassroomsLabel;
    @FXML private Label occupiedClassroomsLabel;
    @FXML private Label activeReservationsLabel;
    @FXML private Label upcomingReservationsLabel;
    @FXML private Label timestampLabel;
    @FXML private FlowPane classroomSummaryPane;

    private final TimetableService timetableService = new TimetableService();
    private final ReservationService reservationService = new ReservationServiceImpl();

    @FXML
    public void initialize() {
        loadStats();
    }

    @FXML
    private void handleRefresh() {
        loadStats();
    }

    private void loadStats() {
        timestampLabel.setText("As of " + LocalDateTime.now().format(TS_FMT));
        try {
            List<Classroom> classrooms = timetableService.getAllClassroomsWithStatus();
            int available = 0;
            int occupied = 0;

            classroomSummaryPane.getChildren().clear();
            for (Classroom room : classrooms) {
                if ("OCCUPIED".equals(room.getCurrentStatus())) {
                    occupied++;
                } else {
                    available++;
                }
                classroomSummaryPane.getChildren().add(buildMiniCard(room));
            }

            totalClassroomsLabel.setText(String.valueOf(classrooms.size()));
            availableClassroomsLabel.setText(String.valueOf(available));
            occupiedClassroomsLabel.setText(String.valueOf(occupied));
            activeReservationsLabel.setText(String.valueOf(reservationService.getActiveReservationCount()));
            upcomingReservationsLabel.setText(String.valueOf(reservationService.getUpcomingReservationCount()));
        } catch (ReservationException e) {
            AlertUtil.showError("Database Error", e.getMessage());
        }
    }

    private VBox buildMiniCard(Classroom room) {
        VBox card = new VBox(8);
        card.setPrefWidth(182);
        card.getStyleClass().add("classroom-card");

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label nameLbl = new Label(room.getClassroomName());
        nameLbl.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0F2A56;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label badge = new Label();
        switch (room.getCurrentStatus()) {
            case "OCCUPIED" -> {
                card.getStyleClass().add("classroom-card-occupied");
                badge.setText("Occupied");
                badge.getStyleClass().add("badge-occupied");
            }
            case "UPCOMING" -> {
                card.getStyleClass().add("classroom-card-upcoming");
                badge.setText("Upcoming");
                badge.getStyleClass().add("badge-upcoming");
            }
            default -> {
                card.getStyleClass().add("classroom-card-available");
                badge.setText("Available");
                badge.getStyleClass().add("badge-available");
            }
        }
        header.getChildren().addAll(nameLbl, spacer, badge);

        Label detail = new Label(room.getStatusDetail());
        detail.setWrapText(true);
        detail.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");

        Label count = new Label(room.getScheduledClassCount() + " weekly classes");
        count.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");

        Button viewBtn = new Button("Timetable");
        viewBtn.getStyleClass().add("btn-secondary");
        viewBtn.setMaxWidth(Double.MAX_VALUE);
        viewBtn.setOnAction(e -> {
            SessionManager.setSelectedClassroom(room);
            DashboardController.getInstance().showTimetable();
        });

        card.getChildren().addAll(header, detail, count, viewBtn);
        return card;
    }

    @FXML
    private void goToClassrooms() {
        DashboardController.getInstance().showClassrooms();
    }

    @FXML
    private void goToTimetable() {
        DashboardController.getInstance().showTimetable();
    }

    @FXML
    private void goToAddClass() {
        DashboardController.getInstance().showAddClass();
    }

    @FXML
    private void goToMakeReservation() {
        DashboardController.getInstance().showMakeReservation();
    }
}
