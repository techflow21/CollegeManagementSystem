package com.college.collegemanagementsystem;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

import com.college.collegemanagementsystem.database.DatabaseManager;
import com.college.collegemanagementsystem.security.SessionManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class MainApplication extends Application {
    private static final Logger logger = LogManager.getLogger(MainApplication.class);

    @Override
    public void start(Stage stage) throws IOException {
        try {
            // Initialize database
            DatabaseManager.initializeDatabase();

            // Load login screen
            FXMLLoader fxmlLoader = new FXMLLoader(MainApplication.class.getResource("/fxml/login.fxml"));
            Scene scene = new Scene(fxmlLoader.load());
            scene.getStylesheets().add(getClass().getResource("/styles/style.css").toExternalForm());
            //scene.getStylesheets().add(getClass().getResource("/styles/responsive.css").toExternalForm());

            stage.setTitle("College Management System");
            stage.setScene(scene);
            stage.setMinWidth(800);
            stage.setMinHeight(700);
            stage.show();

            logger.info("Application started successfully");
        } catch (Exception e) {
            logger.error("Failed to start application", e);
            throw new RuntimeException("Failed to start application", e);
        }
    }

    @Override
    public void stop() {
        SessionManager.getInstance().shutdown();
        logger.info("Application stopped");
    }

    public static void main(String[] args) {
        launch();
    }
}
