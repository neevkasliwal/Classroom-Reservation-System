package com.classroomreservation.controller;

import com.classroomreservation.exception.ReservationException;
import com.classroomreservation.exception.UnauthorizedOperationException;
import com.classroomreservation.model.Classroom;
import com.classroomreservation.model.Timetable;
import com.classroomreservation.model.User;
import com.classroomreservation.service.TimetableService;
import com.classroomreservation.util.AlertUtil;
import com.classroomreservation.util.SessionManager;
import com.classroomreservation.util.ValidationUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.List;

/**
 * Controller for the Teacher-only Cancel Class screen.
 * Enforces role restriction in both UI and TimetableService backend.
 */
public class CancelClassController {

    @FXML private Label accessDeniedBanner;
    @FXML private ComboBox<String> classroomFilterCombo;
    @FXML private ComboBox<String> dayFilterCombo;
    @FXML private Label countLabel;
    @FXML private TableView<Timetable> classesTable;
    @FXML private TableColumn<Timetable, Number> colId;
    @FXML private TableColumn<Timetable, String> colClassroom;
    @FXML private TableColumn<Timetable, String> colDay;
    @FXML private TableColumn<Timetable, String> colTime;
    @FXML private TableColumn<Timetable, String> colSubject;
    @FXML private TableColumn<Timetable, String> colFaculty;
    @FXML private TableColumn<Timetable, String> colSection;
    @FXML private TableColumn<Timetable, String> colStatus;
    @FXML private Label selectedDetailsLabel;
    @FXML private Button cancelClassBtn;

    private final TimetableService timetableService = new TimetableService();
    private List<Classroom> classrooms = List.of();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getTimetableId()));
        colClassroom.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getClassroomName()));
        colDay.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDayOfWeek()));
        colTime.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTimeRangeFormatted()));
        colSubject.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getSubjectName()));
        colFaculty.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getFacultyName() == null ? "-" : data.getValue().getFacultyName()));
        colSection.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getSectionInfo() == null ? "-" : data.getValue().getSectionInfo()));
        colStatus.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getStatus()));

        classesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected == null) {
                selectedDetailsLabel.setText("Select a class row above to inspect details and cancel it.");
            } else {
                selectedDetailsLabel.setText(
                        "ID #" + selected.getTimetableId()
                                + "  |  " + selected.getClassroomName()
                                + "  |  " + selected.getDayOfWeek()
                                + "  |  " + selected.getTimeRangeFormatted()
                                + "  |  Subject: " + selected.getSubjectName()
                                + "  |  Faculty: " + (selected.getFacultyName() == null ? "-" : selected.getFacultyName())
                );
            }
        });

        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null || !currentUser.canCancelClass()) {
            accessDeniedBanner.setText(UnauthorizedOperationException.DEFAULT_CANCEL_CLASS_MESSAGE);
            accessDeniedBanner.setVisible(true);
            accessDeniedBanner.setManaged(true);
            cancelClassBtn.setDisable(true);
        }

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

        dayFilterCombo.getItems().add("All");
        dayFilterCombo.getItems().addAll(ValidationUtil.DAYS_OF_WEEK);
        dayFilterCombo.setValue("All");

        handleFilter();
    }

    @FXML
    private void handleFilter() {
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
        String day = dayFilterCombo.getValue();

        try {
            List<Timetable> activeClasses = timetableService.getActiveClasses(roomId, day);
            classesTable.setItems(FXCollections.observableArrayList(activeClasses));
            countLabel.setText(activeClasses.size() + " active scheduled class(es)");
        } catch (ReservationException e) {
            AlertUtil.showError("Database Error", e.getMessage());
        }
    }

    @FXML
    private void handleCancelClass() {
        Timetable selected = classesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("No Selection", "Please select a scheduled class to cancel.");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Class Cancellation",
                "Are you sure you want to cancel this scheduled class?\n\n"
                        + "Classroom: " + selected.getClassroomName() + "\n"
                        + "Day: " + selected.getDayOfWeek() + "\n"
                        + "Time: " + selected.getTimeRangeFormatted() + "\n"
                        + "Subject: " + selected.getSubjectName() + "\n\n"
                        + "The record will be marked CANCELLED (not deleted) and the slot will become available for reservation."
        );
        if (!confirmed) {
            return;
        }

        try {
            timetableService.cancelClass(SessionManager.getCurrentUser(), selected.getTimetableId());
            AlertUtil.showInfo("Class Cancelled",
                    selected.getSubjectName() + " in " + selected.getClassroomName()
                            + " on " + selected.getDayOfWeek() + " (" + selected.getTimeRangeFormatted()
                            + ") has been marked CANCELLED. The slot is now open for reservations.");
            handleFilter();
        } catch (UnauthorizedOperationException e) {
            AlertUtil.showError("Access Denied", e.getMessage());
        } catch (ReservationException e) {
            AlertUtil.showError("Cancellation Failed", e.getMessage());
        }
    }
}
