package com.classroomreservation.controller;

import com.classroomreservation.Main;
import com.classroomreservation.exception.UnauthorizedOperationException;
import com.classroomreservation.model.User;
import com.classroomreservation.util.AlertUtil;
import com.classroomreservation.util.SessionManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * Main application shell controller holding the role-aware sidebar and
 * swapping views into the center content pane.
 */
public class DashboardController {

    private static DashboardController instance;

    @FXML private Button navDashboardBtn;
    @FXML private Button navClassroomsBtn;
    @FXML private Button navTimetableBtn;
    @FXML private Button navAddClassBtn;
    @FXML private Button navCancelClassBtn;
    @FXML private Button navMakeReservationBtn;
    @FXML private Button navManageReservationsBtn;
    @FXML private Button navHistoryBtn;

    @FXML private Label sidebarUserNameLabel;
    @FXML private Label sidebarUserRoleLabel;
    @FXML private Label pageTitleLabel;
    @FXML private Label pageSubtitleLabel;
    @FXML private Label roleBadgeLabel;
    @FXML private StackPane contentPane;

    private List<Button> navButtons;

    public static DashboardController getInstance() {
        return instance;
    }

    @FXML
    public void initialize() {
        instance = this;
        navButtons = List.of(
                navDashboardBtn, navClassroomsBtn, navTimetableBtn, navAddClassBtn,
                navCancelClassBtn, navMakeReservationBtn, navManageReservationsBtn, navHistoryBtn
        );

        User currentUser = SessionManager.getCurrentUser();
        if (currentUser != null) {
            sidebarUserNameLabel.setText(currentUser.getName());
            sidebarUserRoleLabel.setText(currentUser.getRoleDisplayName());
            roleBadgeLabel.setText(currentUser.getRole());

            if (currentUser.canCancelClass()) {
                roleBadgeLabel.getStyleClass().setAll("role-badge-teacher");
                navCancelClassBtn.setVisible(true);
                navCancelClassBtn.setManaged(true);
            } else {
                roleBadgeLabel.getStyleClass().setAll("role-badge-cr");
                // CR must NOT see the Cancel Class option in the sidebar
                navCancelClassBtn.setVisible(false);
                navCancelClassBtn.setManaged(false);
            }
        }

        showDashboardHome();
    }

    @FXML
    public void showDashboardHome() {
        loadView("/fxml/DashboardHome.fxml", navDashboardBtn,
                "Dashboard", "Overview of all five classrooms and current reservations");
    }

    @FXML
    public void showClassrooms() {
        loadView("/fxml/Classrooms.fxml", navClassroomsBtn,
                "Classrooms", "Live status of C-206 through C-210 and quick availability check");
    }

    @FXML
    public void showTimetable() {
        loadView("/fxml/Timetable.fxml", navTimetableBtn,
                "Weekly Timetable", "Monday to Saturday schedule (regular, available, and cancelled classes)");
    }

    @FXML
    public void showAddClass() {
        loadView("/fxml/AddClass.fxml", navAddClassBtn,
                "Add Class", "Schedule a new class in an available weekly time slot");
    }

    @FXML
    public void showCancelClass() {
        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null || !currentUser.canCancelClass()) {
            AlertUtil.showError("Access Denied",
                    UnauthorizedOperationException.DEFAULT_CANCEL_CLASS_MESSAGE);
            return;
        }
        loadView("/fxml/CancelClass.fxml", navCancelClassBtn,
                "Cancel Class", "Teacher only: mark an existing scheduled class as cancelled");
    }

    @FXML
    public void showMakeReservation() {
        loadView("/fxml/Reservation.fxml", navMakeReservationBtn,
                "Make Reservation", "Reserve an available classroom with automatic conflict detection");
    }

    @FXML
    public void showManageReservations() {
        User currentUser = SessionManager.getCurrentUser();
        String subtitle = (currentUser != null && currentUser.canManageReservations())
                ? "Search, update, or cancel classroom reservations"
                : "View classroom reservations (read-only for Class Representatives)";
        loadView("/fxml/ManageReservations.fxml", navManageReservationsBtn,
                "Manage Reservations", subtitle);
    }

    @FXML
    public void showReservationHistory() {
        loadView("/fxml/ReservationHistory.fxml", navHistoryBtn,
                "Reservation History", "Browse previous and cancelled reservations filtered by room or status");
    }

    @FXML
    private void handleLogout() {
        if (AlertUtil.showConfirmation("Logout", "Are you sure you want to log out?")) {
            SessionManager.clearSession();
            instance = null;
            try {
                Main.showLoginScreen();
            } catch (IOException e) {
                AlertUtil.showError("Error", "Could not return to login screen:\n" + e.getMessage());
            }
        }
    }

    private void loadView(String fxmlPath, Button activeBtn, String title, String subtitle) {
        try {
            Node view = FXMLLoader.load(Objects.requireNonNull(
                    getClass().getResource(fxmlPath), "Missing FXML: " + fxmlPath
            ));
            contentPane.getChildren().setAll(view);
            pageTitleLabel.setText(title);
            pageSubtitleLabel.setText(subtitle);
            setActiveButton(activeBtn);
        } catch (IOException e) {
            AlertUtil.showError("Loading Error", "Failed to load screen " + fxmlPath + ":\n" + e.getMessage());
        }
    }

    private void setActiveButton(Button activeBtn) {
        for (Button btn : navButtons) {
            btn.getStyleClass().remove("nav-button-active");
        }
        if (activeBtn != null && !activeBtn.getStyleClass().contains("nav-button-active")) {
            activeBtn.getStyleClass().add("nav-button-active");
        }
    }
}
