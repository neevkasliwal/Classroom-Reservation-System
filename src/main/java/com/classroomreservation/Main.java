package com.classroomreservation;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;

/**
 * Entry point for the Classroom Reservation System JavaFX desktop application.
 */
public class Main extends Application {

    public static final String APP_TITLE = "Classroom Reservation System";
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        primaryStage.setTitle(APP_TITLE);
        primaryStage.setMinWidth(1050);
        primaryStage.setMinHeight(680);
        showLoginScreen();
        primaryStage.show();
    }

    public static void showLoginScreen() throws IOException {
        setRoot("/fxml/Login.fxml", 960, 620);
        primaryStage.setTitle(APP_TITLE + " - Login");
        primaryStage.centerOnScreen();
    }

    public static void showDashboard() throws IOException {
        setRoot("/fxml/Dashboard.fxml", 1280, 780);
        primaryStage.setTitle(APP_TITLE + " - Dashboard");
        primaryStage.centerOnScreen();
    }

    private static void setRoot(String fxmlPath, double width, double height) throws IOException {
        Parent root = FXMLLoader.load(Objects.requireNonNull(
                Main.class.getResource(fxmlPath), "Missing FXML resource: " + fxmlPath
        ));
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(Objects.requireNonNull(
                Main.class.getResource("/css/style.css"), "Missing stylesheet: /css/style.css"
        ).toExternalForm());
        primaryStage.setScene(scene);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
