package com.classroomreservation.controller;

import com.classroomreservation.Main;
import com.classroomreservation.dao.UserDAO;
import com.classroomreservation.database.DatabaseConnection;
import com.classroomreservation.model.User;
import com.classroomreservation.util.AlertUtil;
import com.classroomreservation.util.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.sql.SQLException;

/**
 * Handles authentication on the Login screen.
 */
public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Label dbStatusLabel;

    private final UserDAO userDAO = new UserDAO();

    @FXML
    public void initialize() {
        if (DatabaseConnection.testConnection()) {
            dbStatusLabel.setText("● Connected to MySQL (classroom_reservation_system)");
            dbStatusLabel.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #15803D; -fx-font-weight: bold;");
        } else {
            dbStatusLabel.setText("● MySQL not reachable. Check db.properties and ensure MySQL is running.");
            dbStatusLabel.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #B91C1C; -fx-font-weight: bold;");
        }
    }

    @FXML
    private void handleLogin() {
        hideError();
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            showError("Please enter both username and password.");
            return;
        }

        try {
            User user = userDAO.authenticate(username.trim(), password);
            if (user == null) {
                showError("Invalid username or password. Please try again.");
                return;
            }
            SessionManager.setCurrentUser(user);
            Main.showDashboard();
        } catch (SQLException e) {
            showError("Database connection failed. Please verify MySQL is running and db.properties is configured.");
            AlertUtil.showError("Database Error", "Could not connect to MySQL:\n" + e.getMessage());
        } catch (IOException e) {
            AlertUtil.showError("Navigation Error", "Unable to open dashboard:\n" + e.getMessage());
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
