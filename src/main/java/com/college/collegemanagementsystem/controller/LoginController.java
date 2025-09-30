package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.security.SessionManager;
import com.college.collegemanagementsystem.service.UserService;
import com.college.collegemanagementsystem.util.AlertUtil;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class LoginController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;

    private final UserService userService = new UserService();

    @FXML
    protected void handleLogin(ActionEvent event) {
        String username = usernameField.getText();
        String password = passwordField.getText();

        try {
            // Authenticate user
            var user = userService.authenticate(username, password);

            // Create session
            SessionManager.getInstance().login(user);

            // Load dashboard
            loadDashboard();
        } catch (Exception e) {
            AlertUtil.showError("Login Failed", e.getMessage());
        }
    }

    @FXML
    protected void handleExit(ActionEvent event) {
        Platform.exit();
    }

    private void loadDashboard() {
        try {
            URL dashboardUrl = getClass().getResource("/fxml/dashboard.fxml");
            if (dashboardUrl == null) {
                throw new IOException("Dashboard FXML file not found");
            }

            FXMLLoader loader = new FXMLLoader(dashboardUrl);
            Parent root = loader.load();

            Scene scene = new Scene(root);
            URL styleCss = getClass().getResource("/styles/style.css");
            if (styleCss != null) {
                scene.getStylesheets().add(styleCss.toExternalForm());
            }

            Stage stage = (Stage) usernameField.getScene().getWindow();

            // Set window size to match dashboard (85% width, 90% height of screen)
            Screen screen = Screen.getPrimary();
            javafx.geometry.Rectangle2D bounds = screen.getVisualBounds();
            double windowWidth = bounds.getWidth() * 0.75;
            double windowHeight = bounds.getHeight() * 0.90;

            stage.setMinWidth(800);
            stage.setMinHeight(700);
            stage.setWidth(windowWidth);
            stage.setHeight(windowHeight);

            // Center the window
            stage.setX(bounds.getMinX() + (bounds.getWidth() - windowWidth) / 2);
            stage.setY(bounds.getMinY() + (bounds.getHeight() - windowHeight) / 2);

            stage.setScene(scene);
            stage.setTitle("College Management System - Dashboard");
        } catch (IOException e) {
            AlertUtil.showError("Navigation Error", "Could not load dashboard: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
