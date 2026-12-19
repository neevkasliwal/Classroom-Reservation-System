package com.classroomreservation.controller;

import com.classroomreservation.exception.ReservationException;
import com.classroomreservation.exception.UnauthorizedOperationException;
import com.classroomreservation.model.Classroom;
import com.classroomreservation.model.Reservation;
import com.classroomreservation.model.User;
import com.classroomreservation.service.ReservationService;
import com.classroomreservation.service.ReservationServiceImpl;
import com.classroomreservation.service.TimetableService;
import com.classroomreservation.util.AlertUtil;
import com.classroomreservation.util.SessionManager;
import com.classroomreservation.util.ValidationUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Controller for viewing, searching, updating, and cancelling reservations.
 * Teachers can update/cancel reservations; CRs have read-only access enforced in both UI and service.
 */
public class ManageReservationController {

    @FXML private TextField searchField;
    @FXML private Button updateBtn;
    @FXML private Button cancelBtn;
    @FXML private Label roleNoticeLabel;
    @FXML private Label summaryLabel;

    @FXML private TableView<Reservation> reservationsTable;
    @FXML private TableColumn<Reservation, Number> colId;
    @FXML private TableColumn<Reservation, String> colUserName;
    @FXML private TableColumn<Reservation, String> colClassroom;
    @FXML private TableColumn<Reservation, String> colDate;
    @FXML private TableColumn<Reservation, String> colStart;
    @FXML private TableColumn<Reservation, String> colEnd;
    @FXML private TableColumn<Reservation, String> colPurpose;
    @FXML private TableColumn<Reservation, String> colStatus;

    private final ReservationService reservationService = new ReservationServiceImpl();
    private final TimetableService timetableService = new TimetableService();
    private final ObservableList<Reservation> masterData = FXCollections.observableArrayList();
    private FilteredList<Reservation> filteredData;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getReservationId()));
        colUserName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUserName()));
        colClassroom.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getClassroomName()));
        colDate.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getReservationDate() == null ? "" : d.getValue().getReservationDate().toString()));
        colStart.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStartTimeFormatted()));
        colEnd.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEndTimeFormatted()));
        colPurpose.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPurpose()));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));

        filteredData = new FilteredList<>(masterData, p -> true);
        reservationsTable.setItems(filteredData);

        searchField.textProperty().addListener((obs, oldVal, query) -> applySearch(query));

        User currentUser = SessionManager.getCurrentUser();
        boolean isTeacher = currentUser != null && currentUser.canManageReservations();
        updateBtn.setVisible(isTeacher);
        updateBtn.setManaged(isTeacher);
        cancelBtn.setVisible(isTeacher);
        cancelBtn.setManaged(isTeacher);

        if (!isTeacher) {
            roleNoticeLabel.setText("View-only mode: Class Representatives can view reservations and make new bookings, while Teachers can update or cancel existing reservations.");
            roleNoticeLabel.setVisible(true);
            roleNoticeLabel.setManaged(true);
        }

        loadReservations();
    }

    @FXML
    public void loadReservations() {
        try {
            List<Reservation> all = reservationService.getAllReservations();
            masterData.setAll(all);
            applySearch(searchField.getText());
        } catch (ReservationException e) {
            AlertUtil.showError("Database Error", e.getMessage());
        }
    }

    private void applySearch(String query) {
        String lower = query == null ? "" : query.trim().toLowerCase();
        filteredData.setPredicate(r -> {
            if (lower.isEmpty()) {
                return true;
            }
            return String.valueOf(r.getReservationId()).contains(lower)
                    || (r.getUserName() != null && r.getUserName().toLowerCase().contains(lower))
                    || (r.getClassroomName() != null && r.getClassroomName().toLowerCase().contains(lower))
                    || (r.getPurpose() != null && r.getPurpose().toLowerCase().contains(lower))
                    || (r.getStatus() != null && r.getStatus().toLowerCase().contains(lower));
        });
        summaryLabel.setText("Showing " + filteredData.size() + " of " + masterData.size() + " reservation(s)");
    }

    @FXML
    private void handleUpdate() {
        Reservation selected = reservationsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("No Selection", "Please select an active reservation to update.");
            return;
        }
        if (Reservation.STATUS_CANCELLED.equalsIgnoreCase(selected.getStatus())) {
            AlertUtil.showWarning("Cannot Update", "Cancelled reservations cannot be updated.");
            return;
        }

        List<Classroom> classrooms;
        try {
            classrooms = timetableService.getAllClassroomsWithStatus();
        } catch (ReservationException e) {
            AlertUtil.showError("Database Error", e.getMessage());
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Update Reservation #" + selected.getReservationId());
        dialog.setHeaderText("Modify booking details. Availability will be re-checked.");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField nameField = new TextField(selected.getUserName());
        ComboBox<Classroom> roomCombo = new ComboBox<>(FXCollections.observableArrayList(classrooms));
        for (Classroom c : classrooms) {
            if (c.getClassroomId() == selected.getClassroomId()) {
                roomCombo.setValue(c);
                break;
            }
        }
        DatePicker datePicker = new DatePicker(selected.getReservationDate());
        ComboBox<String> startCombo = new ComboBox<>(FXCollections.observableArrayList(ValidationUtil.COMMON_TIME_SLOTS));
        startCombo.setEditable(true);
        startCombo.getEditor().setText(selected.getStartTime().toString().substring(0, 5));

        ComboBox<String> endCombo = new ComboBox<>(FXCollections.observableArrayList(ValidationUtil.COMMON_TIME_SLOTS));
        endCombo.setEditable(true);
        endCombo.getEditor().setText(selected.getEndTime().toString().substring(0, 5));

        TextField purposeField = new TextField(selected.getPurpose());
        TextArea descArea = new TextArea(selected.getDescription() == null ? "" : selected.getDescription());
        descArea.setPrefRowCount(2);

        grid.add(new Label("User Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Classroom:"), 0, 1);
        grid.add(roomCombo, 1, 1);
        grid.add(new Label("Date:"), 0, 2);
        grid.add(datePicker, 1, 2);
        grid.add(new Label("Start Time (HH:mm):"), 0, 3);
        grid.add(startCombo, 1, 3);
        grid.add(new Label("End Time (HH:mm):"), 0, 4);
        grid.add(endCombo, 1, 4);
        grid.add(new Label("Purpose:"), 0, 5);
        grid.add(purposeField, 1, 5);
        grid.add(new Label("Description:"), 0, 6);
        grid.add(descArea, 1, 6);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                Classroom room = roomCombo.getValue();
                if (room == null) {
                    throw new ReservationException("Please select a classroom.");
                }
                LocalDate date = datePicker.getValue();
                LocalTime start = ValidationUtil.parseTime(startCombo.getEditor().getText(), "Start time");
                LocalTime end = ValidationUtil.parseTime(endCombo.getEditor().getText(), "End time");

                reservationService.updateReservation(
                        SessionManager.getCurrentUser(),
                        selected.getReservationId(),
                        nameField.getText(),
                        room.getClassroomId(),
                        date,
                        start,
                        end,
                        purposeField.getText(),
                        descArea.getText()
                );

                AlertUtil.showInfo("Updated", "Reservation #" + selected.getReservationId() + " has been updated successfully.");
                loadReservations();
            } catch (UnauthorizedOperationException e) {
                AlertUtil.showError("Access Denied", e.getMessage());
            } catch (ReservationException e) {
                AlertUtil.showError("Update Rejected", e.getMessage());
            }
        }
    }

    @FXML
    private void handleCancel() {
        Reservation selected = reservationsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("No Selection", "Please select a reservation to cancel.");
            return;
        }
        if (Reservation.STATUS_CANCELLED.equalsIgnoreCase(selected.getStatus())) {
            AlertUtil.showWarning("Already Cancelled", "Reservation #" + selected.getReservationId() + " is already cancelled.");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Reservation Cancellation",
                "Cancel Reservation #" + selected.getReservationId() + "?\n"
                        + selected.getClassroomName() + " on " + selected.getReservationDate()
                        + " (" + selected.getStartTimeFormatted() + " - " + selected.getEndTimeFormatted() + ")\n\n"
                        + "The record will remain in history with status CANCELLED."
        );
        if (!confirmed) {
            return;
        }

        try {
            reservationService.cancelReservation(SessionManager.getCurrentUser(), selected.getReservationId());
            AlertUtil.showInfo("Cancelled", "Reservation #" + selected.getReservationId() + " has been marked CANCELLED.");
            loadReservations();
        } catch (UnauthorizedOperationException e) {
            AlertUtil.showError("Access Denied", e.getMessage());
        } catch (ReservationException e) {
            AlertUtil.showError("Cancellation Failed", e.getMessage());
        }
    }
}
