package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.service.*;
import com.college.collegemanagementsystem.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.print.PrinterJob;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class ReportCardController implements Initializable {
    @FXML
    private ComboBox<String> studentCombo;
    @FXML
    private ComboBox<String> sessionCombo;
    @FXML
    private ComboBox<String> termCombo;
    @FXML
    private Button generateButton;
    @FXML
    private VBox reportCardContainer;

    private StudentService studentService = new StudentService();
    private SessionService sessionService = new SessionService();
    private TermService termService = new TermService();
    private ReportCardService reportCardService = new ReportCardService();
    private ObservableList<String> studentNames = FXCollections.observableArrayList();
    private ObservableList<String> sessionNames = FXCollections.observableArrayList();
    private ObservableList<String> termNames = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadStudents();
        loadSessions();
        setupSessionTermListener();
    }

    private void loadStudents() {
        try {
            studentNames.clear();
            var students = studentService.getAllStudents();
            for (var student : students) {
                studentNames.add(student.getFirstName() + " " + student.getLastName() + " (" + student.getStudentId() + ")");
            }
            studentCombo.setItems(studentNames);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load students: " + e.getMessage());
        }
    }

    private void loadSessions() {
        try {
            sessionNames.clear();
            var sessions = sessionService.getAllSessions();
            for (var session : sessions) {
                sessionNames.add(session.getSessionName());
            }
            sessionCombo.setItems(sessionNames);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load sessions: " + e.getMessage());
        }
    }

    private void setupSessionTermListener() {
        sessionCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                loadTermsForSession(getSessionIdByName(newVal));
            } else {
                termCombo.setItems(FXCollections.observableArrayList());
            }
        });
    }

    private void loadTermsForSession(int sessionId) {
        try {
            termNames.clear();
            var terms = termService.getTermsBySession(sessionId);
            for (var term : terms) {
                termNames.add(term.getTermName());
            }
            termCombo.setItems(termNames);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load terms: " + e.getMessage());
        }
    }

    @FXML
    protected void handleGenerateReportCard(ActionEvent event) {
        String studentSelection = studentCombo.getValue();
        String sessionSelection = sessionCombo.getValue();
        String termSelection = termCombo.getValue();

        if (studentSelection == null || sessionSelection == null || termSelection == null) {
            AlertUtil.showError("Validation Error", "Please select student, session, and term");
            return;
        }

        try {
            int studentId = getStudentIdByName(studentSelection);
            int sessionId = getSessionIdByName(sessionSelection);
            int termId = getTermIdByName(termSelection, sessionId);

            var reportCardData = reportCardService.generateReportCard(studentId, sessionId, termId);
            displayReportCard(reportCardData);

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to generate report card: " + e.getMessage());
        }
    }

    @FXML
    protected void handlePrintReportCard(ActionEvent event) {
        if (reportCardContainer.getChildren().isEmpty()) {
            AlertUtil.showError("Error", "No report card to print");
            return;
        }

        PrinterJob job = PrinterJob.createPrinterJob();
        if (job != null && job.showPrintDialog(reportCardContainer.getScene().getWindow())) {
            boolean success = job.printPage(reportCardContainer);
            if (success) {
                job.endJob();
                AlertUtil.showInfo("Success", "Report card printed successfully!");
            }
        }
    }

    private void displayReportCard(ReportCardService.ReportCardData reportCardData) {
        reportCardContainer.getChildren().clear();

        // School Header
        Text schoolHeader = new Text("COLLEGE MANAGEMENT SYSTEM");
        schoolHeader.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        schoolHeader.setStyle("-fx-fill: #1a2a6c;");

        Text reportCardTitle = new Text("STUDENT REPORT CARD");
        reportCardTitle.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        reportCardTitle.setStyle("-fx-fill: #b21f1f;");

        // Student Information
        Text studentInfo = new Text(String.format(
                "Student: %s %s (%s)\n" +
                        "Class: %s\n" +
                        "Session: %s\n" +
                        "Term: %s",
                reportCardData.getStudent().getFirstName(),
                reportCardData.getStudent().getLastName(),
                reportCardData.getStudent().getStudentId(),
                reportCardData.getStudent().getClassName(),
                reportCardData.getSession().getSessionName(),
                reportCardData.getTerm().getTermName()
        ));
        studentInfo.setFont(Font.font("Arial", 14));

        // Results Table Header
        Text resultsHeader = new Text("\nACADEMIC PERFORMANCE\n");
        resultsHeader.setFont(Font.font("Arial", FontWeight.BOLD, 16));

        // Results
        StringBuilder resultsBuilder = new StringBuilder();
        resultsBuilder.append(String.format("%-30s %-15s %-15s %-10s\n",
                "Subject", "Marks Obtained", "Total Marks", "Grade"));
        resultsBuilder.append("-".repeat(70)).append("\n");

        for (var result : reportCardData.getResults()) {
            resultsBuilder.append(String.format("%-30s %-15.1f %-15.1f %-10s\n",
                    result.getSubjectName(),
                    result.getMarksObtained(),
                    result.getTotalMarks(),
                    result.getGrade()
            ));
        }

        // Overall Performance
        Text overallPerformance = new Text(String.format(
                "\nOVERALL PERFORMANCE\n" +
                        "Overall Average: %.2f%%\n" +
                        "Overall Grade: %s",
                reportCardData.getOverallAverage(),
                reportCardData.getOverallGrade()
        ));
        overallPerformance.setFont(Font.font("Arial", FontWeight.BOLD, 14));

        // Add all components to container
        reportCardContainer.getChildren().addAll(
                schoolHeader,
                new Text("\n"),
                reportCardTitle,
                new Text("\n"),
                studentInfo,
                new Text("\n"),
                resultsHeader,
                new Text(resultsBuilder.toString()),
                new Text("\n"),
                overallPerformance
        );
    }

    private int getStudentIdByName(String studentDisplay) {
        if (studentDisplay == null) return 0;
        try {
            var students = studentService.getAllStudents();
            for (var student : students) {
                String display = student.getFirstName() + " " + student.getLastName() + " (" + student.getStudentId() + ")";
                if (studentDisplay.equals(display)) {
                    return student.getId();
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return 0;
    }

    private int getSessionIdByName(String sessionName) {
        if (sessionName == null) return 0;
        try {
            var sessions = sessionService.getAllSessions();
            for (var session : sessions) {
                if (sessionName.equals(session.getSessionName())) {
                    return session.getId();
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return 0;
    }

    private int getTermIdByName(String termName, int sessionId) {
        if (termName == null) return 0;
        try {
            var terms = termService.getTermsBySession(sessionId);
            for (var term : terms) {
                if (termName.equals(term.getTermName())) {
                    return term.getId();
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return 0;
    }
}