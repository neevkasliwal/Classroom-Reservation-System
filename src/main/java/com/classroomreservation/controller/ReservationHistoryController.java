package com.classroomreservation.controller;

import com.classroomreservation.exception.ReservationException;
import com.classroomreservation.model.Classroom;
import com.classroomreservation.model.Reservation;
import com.classroomreservation.service.ReservationService;
import com.classroomreservation.service.ReservationServiceImpl;
import com.classroomreservation.service.TimetableService;
import com.classroomreservation.util.AlertUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.List;

/**
 * Controller for the Reservation History screen with classroom and status filters.
 */
public class ReservationHistoryController {

    @FXML private ComboBox<String> classroomFilterCombo;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private Label countLabel;
    @FXML private TableView<Reservation> historyTable;
    @FXML private TableColumn<Reservation, Number> colId;
    @FXML private TableColumn<Reservation, String> colDate;
    @FXML private TableColumn<Reservation, String> colClassroom;
    @FXML private TableColumn<Reservation, String> colUserName;
    @FXML private TableColumn<Reservation, String> colTime;
    @FXML private TableColumn<Reservation, String> colPurpose;
    @FXML private TableColumn<Reservation, String> colStatus;

    private final ReservationService reservationService = new ReservationServiceImpl();
    private final TimetableService timetableService = new TimetableService();
    private List<Classroom> classrooms = List.of();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getReservationId()));
        colDate.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getReservationDate() == null ? "" : d.getValue().getReservationDate().toString()));
        colClassroom.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getClassroomName()));
        colUserName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUserName()));
        colTime.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getStartTimeFormatted() + " - " + d.getValue().getEndTimeFormatted()));
        colPurpose.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPurpose()));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));

        classroomFilterCombo.getItems().add("All");
        try {
            classrooms = timetableService.getAllClassroomsWithStatus();
            for (Classroom c : classrooms) {
                classroomFilterCombo.getItems().add(c.getClassroomName());
            }
        } catch (ReservationException e) {
            AlertUtil.showError("Database Error", e.getMessage());
        }
        classroomFilterCombo.setValue("All");

        statusFilterCombo.getItems().setAll("All", "ACTIVE", "CANCELLED");
        statusFilterCombo.setValue("All");

        loadHistory();
    }

    @FXML
    public void loadHistory() {
        Integer roomId = null;
        String roomName = classroomFilterCombo.getValue();
        if (roomName != null && !"All".equalsIgnoreCase(roomName)) {
            for (Classroom c : classrooms) {
                if (c.getClassroomName().equalsIgnoreCase(roomName)) {
                    roomId = c.getClassroomId();
                    break;
                }
            }
        }
        String status = statusFilterCombo.getValue();

        try {
            List<Reservation> history = reservationService.getReservationHistory(roomId, status);
            historyTable.setItems(FXCollections.observableArrayList(history));
            countLabel.setText(history.size() + " record(s)");
        } catch (ReservationException e) {
            AlertUtil.showError("Database Error", e.getMessage());
        }
    }
}
