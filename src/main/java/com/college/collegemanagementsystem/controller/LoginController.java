package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.security.SessionManager;
import com.college.collegemanagementsystem.service.UserService;
import com.college.collegemanagementsystem.util.AlertUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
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
            SessionManager.getInstance().login(user);
            loadDashboard();
        } catch (Exception e) {
            AlertUtil.showError("Login Failed", e.getMessage());
        }
    }

    @FXML
    protected void handleExit(ActionEvent event) {
        System.exit(0);
    }

    private void loadDashboard() {
        try {
            // Use getResource to get the correct path
            URL dashboardUrl = getClass().getResource("/fxml/dashboard.fxml");
            if (dashboardUrl == null) {
                throw new IOException("Dashboard FXML file not found at /fxml/dashboard.fxml");
            }

            FXMLLoader loader = new FXMLLoader(dashboardUrl);
            Parent root = loader.load();

            // Load CSS files
            Scene scene = new Scene(root);
            URL styleCss = getClass().getResource("/styles/style.css");

            if (styleCss != null) {
                scene.getStylesheets().add(styleCss.toExternalForm());
            }

            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setScene(scene);
            stage.setTitle("College Management System - Dashboard");
        } catch (IOException e) {
            AlertUtil.showError("Navigation Error", "Could not load dashboard: " + e.getMessage());
            e.printStackTrace();
        }
    }
}