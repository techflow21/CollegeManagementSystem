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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.fxml.Initializable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class LoginController implements Initializable {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;

    @FXML
    private ImageView schLogoView;

    private final UserService userService = new UserService();
    private static final Logger logger = LogManager.getLogger(DashboardController.class);

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadLogoSafely();
    }

    private void loadLogoSafely() {
        try {
            URL logoUrl = getClass().getResource("/images/schlogo.png");
            if (logoUrl != null) {
                Image logoImage = new Image(logoUrl.toExternalForm(), 178, 178, true, true);
                if (logoImage.getException() == null) {
                    schLogoView.setImage(logoImage);
                    schLogoView.setVisible(true);
                    schLogoView.setPreserveRatio(true);
                    schLogoView.setFitWidth(178);
                    schLogoView.setFitHeight(178);
                } else {
                    // Logo file exists but is corrupted
                    schLogoView.setVisible(false);
                }
            } else {
                // Logo file doesn't exist
                schLogoView.setVisible(false);
            }
        } catch (Exception e) {
            // Handle any exception during logo loading
            schLogoView.setVisible(false);
        }
    }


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

    // In LoginController.java, update the loadDashboard method:
    private void loadDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/dashboard.fxml"));
            if (loader.getLocation() == null) {
                throw new IOException("Dashboard FXML file not found at /fxml/dashboard.fxml");
            }

            Parent root = loader.load();

            Scene scene = new Scene(root);
            // Only load the main CSS file
            URL cssUrl = getClass().getResource("/styles/style.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            } else {
                logger.warn("Style.css not found");
            }

            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setScene(scene);
            stage.setTitle("College Management System - Dashboard");

            logger.debug("Dashboard loaded successfully");

        } catch (IOException e) {
            logger.error("Error loading dashboard", e);
            AlertUtil.showError("Navigation Error", "Could not load dashboard: " + e.getMessage());
        } catch (Exception e) {
            logger.error("Unexpected error loading dashboard", e);
            AlertUtil.showError("Navigation Error", "Unexpected error loading dashboard: " + e.getMessage());
        }
    }

    /*private void loadDashboard() {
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
            *//*double windowWidth = bounds.getWidth() * 0.75;
            double windowHeight = bounds.getHeight() * 0.90;

            stage.setMinWidth(800);
            stage.setMinHeight(700);*//*

            double windowWidth = bounds.getWidth() * 0.80;
            double windowHeight = bounds.getHeight() * 0.90;

            stage.setMinWidth(1200);
            stage.setMinHeight(750);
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
    }*/
}
