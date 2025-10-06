package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.model.ResultRow;
import com.college.collegemanagementsystem.util.AlertUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;

public class ResultDetailsController implements Initializable {
    @FXML
    private Label studentIdLabel;
    @FXML
    private Label studentNameLabel;
    @FXML
    private Label subjectNameLabel;
    @FXML
    private TextField testField;
    @FXML
    private TextField caField;
    @FXML
    private TextField examField;
    @FXML
    private Label totalLabel;
    @FXML
    private Label gradeLabel;
    @FXML
    private Button saveButton;
    @FXML
    private Button cancelButton;

    private ResultRow currentResultRow;
    private String dialogTitle;
    private ResultDetailsCallback callback;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupFields();
    }

    public void setResultRow(ResultRow resultRow) {
        this.currentResultRow = resultRow;
        if (resultRow != null) {
            loadResultData();
        }
    }

    public void setTitle(String title) {
        this.dialogTitle = title;
    }

    public void setCallback(ResultDetailsCallback callback) {
        this.callback = callback;
    }

    private void setupFields() {
        // Add listeners for real-time calculation
        testField.textProperty().addListener((obs, oldVal, newVal) -> updateCalculations());
        caField.textProperty().addListener((obs, oldVal, newVal) -> updateCalculations());
        examField.textProperty().addListener((obs, oldVal, newVal) -> updateCalculations());
    }

    private void loadResultData() {
        if (currentResultRow != null) {
            studentIdLabel.setText(currentResultRow.getStudentId());
            studentNameLabel.setText(currentResultRow.getStudentName());
            subjectNameLabel.setText(currentResultRow.getSubjectName());
            testField.setText(currentResultRow.getTest());
            caField.setText(currentResultRow.getCa());
            examField.setText(currentResultRow.getExam());
            totalLabel.setText(currentResultRow.getTotal());
            gradeLabel.setText(currentResultRow.getGrade());
        }
    }

    private void updateCalculations() {
        try {
            double test = parseDouble(testField.getText());
            double ca = parseDouble(caField.getText());
            double exam = parseDouble(examField.getText());
            double total = test + ca + exam;
            String grade = calculateGrade(total);

            totalLabel.setText(String.format("%.1f", total));
            gradeLabel.setText(grade);
        } catch (NumberFormatException e) {
            totalLabel.setText("0.0");
            gradeLabel.setText("F");
        }
    }

    @FXML
    protected void handleSave(ActionEvent event) {
        if (currentResultRow == null) {
            AlertUtil.showError("Data Error", "No result data to save");
            return;
        }

        try {
            // Validate input
            double test = parseDouble(testField.getText());
            double ca = parseDouble(caField.getText());
            double exam = parseDouble(examField.getText());

            if (test < 0 || test > 100) {
                AlertUtil.showError("Validation Error", "Test marks must be between 0 and 100");
                return;
            }
            if (ca < 0 || ca > 100) {
                AlertUtil.showError("Validation Error", "CA marks must be between 0 and 100");
                return;
            }
            if (exam < 0 || exam > 100) {
                AlertUtil.showError("Validation Error", "Exam marks must be between 0 and 100");
                return;
            }

            // Update the result row
            currentResultRow.setTest(String.valueOf(test));
            currentResultRow.setCa(String.valueOf(ca));
            currentResultRow.setExam(String.valueOf(exam));
            currentResultRow.updateCalculatedFields();

            // Notify callback if provided
            if (callback != null) {
                callback.onResultUpdated(currentResultRow);
            }

            // Close dialog
            Stage stage = (Stage) saveButton.getScene().getWindow();
            stage.close();

            AlertUtil.showInfo("Success", "Result updated successfully!");

        } catch (NumberFormatException e) {
            AlertUtil.showError("Validation Error", "Please enter valid numbers for all fields");
        }
    }

    @FXML
    protected void handleCancel(ActionEvent event) {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    private double parseDouble(String value) throws NumberFormatException {
        if (value == null || value.trim().isEmpty()) {
            return 0.0;
        }
        return Double.parseDouble(value.trim());
    }

    private String calculateGrade(double total) {
        if (total >= 75) return "A";
        if (total >= 70) return "B";
        if (total >= 60) return "C";
        if (total >= 50) return "D";
        if (total >= 40) return "E";
        return "F";
    }

    // Callback interface
    public interface ResultDetailsCallback {
        void onResultUpdated(ResultRow updatedResult);
    }
}
