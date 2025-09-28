package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Result;
import com.college.collegemanagementsystem.service.*;
import com.college.collegemanagementsystem.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.util.ResourceBundle;

public class ResultController implements Initializable {
    @FXML
    private ComboBox<String> studentCombo;
    @FXML
    private ComboBox<String> subjectCombo;
    @FXML
    private ComboBox<String> termCombo;
    @FXML
    private ComboBox<String> sessionCombo;
    @FXML
    private ComboBox<String> classCombo;
    @FXML
    private Spinner<Double> marksObtainedSpinner;
    @FXML
    private Spinner<Double> totalMarksSpinner;
    @FXML
    private Label gradeLabel;
    @FXML
    private TableView<Result> resultTable;
    @FXML
    private TableColumn<Result, String> studentNameCol;
    @FXML
    private TableColumn<Result, String> subjectNameCol;
    @FXML
    private TableColumn<Result, String> termNameCol;
    @FXML
    private TableColumn<Result, String> sessionNameCol;
    @FXML
    private TableColumn<Result, String> marksCol;
    @FXML
    private TableColumn<Result, String> gradeCol;
    @FXML
    private Button createResultButton;
    @FXML
    private Button updateResultButton;
    @FXML
    private Button deleteResultButton;

    private ResultService resultService = new ResultService();
    private StudentService studentService = new StudentService();
    private SubjectService subjectService = new SubjectService();
    private TermService termService = new TermService();
    private SessionService sessionService = new SessionService();
    private ClassService classService = new ClassService();
    private ObservableList<Result> resultList = FXCollections.observableArrayList();
    private ObservableList<String> studentNames = FXCollections.observableArrayList();
    private ObservableList<String> subjectNames = FXCollections.observableArrayList();
    private ObservableList<String> termNames = FXCollections.observableArrayList();
    private ObservableList<String> sessionNames = FXCollections.observableArrayList();
    private ObservableList<String> classNames = FXCollections.observableArrayList();
    private boolean isEditing = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupSpinners();
        loadAllData();
        setupTableColumns();
        loadResults();
        setupButtonStates();

        // Set up listeners for real-time grade calculation
        marksObtainedSpinner.valueProperty().addListener((obs, oldVal, newVal) -> calculateGrade());
        totalMarksSpinner.valueProperty().addListener((obs, oldVal, newVal) -> calculateGrade());

        // Set up table selection listener
        resultTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            handleTableSelection(newSelection);
        });
    }

    private void setupSpinners() {
        SpinnerValueFactory<Double> marksFactory =
                new SpinnerValueFactory.DoubleSpinnerValueFactory(0.0, 100.0, 0.0, 1.0);
        marksObtainedSpinner.setValueFactory(marksFactory);

        SpinnerValueFactory<Double> totalFactory =
                new SpinnerValueFactory.DoubleSpinnerValueFactory(1.0, 200.0, 100.0, 1.0);
        totalMarksSpinner.setValueFactory(totalFactory);
    }

    private void loadAllData() {
        loadStudents();
        loadSubjects();
        loadTerms();
        loadSessions();
        loadClasses();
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

    private void loadSubjects() {
        try {
            subjectNames.clear();
            var subjects = subjectService.getAllSubjects();
            for (var subject : subjects) {
                subjectNames.add(subject.getSubjectName() + " (" + subject.getSubjectCode() + ")");
            }
            subjectCombo.setItems(subjectNames);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load subjects: " + e.getMessage());
        }
    }

    private void loadTerms() {
        try {
            termNames.clear();
            var terms = termService.getAllTerms();
            for (var term : terms) {
                termNames.add(term.getTermName() + " - " + term.getSessionName());
            }
            termCombo.setItems(termNames);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load terms: " + e.getMessage());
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

    private void loadClasses() {
        try {
            classNames.clear();
            var classes = classService.getAllClasses();
            for (var clazz : classes) {
                classNames.add(clazz.getClassName() + " (" + clazz.getClassCode() + ")");
            }
            classCombo.setItems(classNames);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load classes: " + e.getMessage());
        }
    }

    private void setupTableColumns() {
        studentNameCol.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        subjectNameCol.setCellValueFactory(new PropertyValueFactory<>("subjectName"));
        termNameCol.setCellValueFactory(new PropertyValueFactory<>("termName"));
        sessionNameCol.setCellValueFactory(new PropertyValueFactory<>("sessionName"));
        marksCol.setCellValueFactory(cellData -> {
            Result result = cellData.getValue();
            return new javafx.beans.property.SimpleStringProperty(
                    String.format("%.1f / %.1f (%.1f%%)",
                            result.getMarksObtained(),
                            result.getTotalMarks(),
                            result.getPercentage())
            );
        });
        gradeCol.setCellValueFactory(new PropertyValueFactory<>("grade"));
    }

    private void setupButtonStates() {
        updateResultButton.setDisable(true);
        deleteResultButton.setDisable(true);
    }

    @FXML
    protected void handleCreateResult(ActionEvent event) {
        if (isEditing) {
            resetForm();
        }

        try {
            Result result = new Result();
            result.setStudentId(getStudentIdByName(studentCombo.getValue()));
            result.setSubjectId(getSubjectIdByName(subjectCombo.getValue()));
            result.setTermId(getTermIdByName(termCombo.getValue()));
            result.setSessionId(getSessionIdByName(sessionCombo.getValue()));
            result.setClassId(getClassIdByName(classCombo.getValue()));
            result.setMarksObtained(marksObtainedSpinner.getValue());
            result.setTotalMarks(totalMarksSpinner.getValue());

            resultService.createResult(result);
            AlertUtil.showInfo("Success", "Result created successfully!");
            loadResults();
            clearForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to create result: " + e.getMessage());
        }
    }

    @FXML
    protected void handleUpdateResult(ActionEvent event) {
        Result selectedResult = resultTable.getSelectionModel().getSelectedItem();
        if (selectedResult == null) {
            AlertUtil.showError("Selection Error", "Please select a result to update");
            return;
        }

        try {
            Result result = new Result();
            result.setId(selectedResult.getId());
            result.setStudentId(getStudentIdByName(studentCombo.getValue()));
            result.setSubjectId(getSubjectIdByName(subjectCombo.getValue()));
            result.setTermId(getTermIdByName(termCombo.getValue()));
            result.setSessionId(getSessionIdByName(sessionCombo.getValue()));
            result.setClassId(getClassIdByName(classCombo.getValue()));
            result.setMarksObtained(marksObtainedSpinner.getValue());
            result.setTotalMarks(totalMarksSpinner.getValue());

            resultService.updateResult(result);
            AlertUtil.showInfo("Success", "Result updated successfully!");
            loadResults();
            resetForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to update result: " + e.getMessage());
        }
    }

    @FXML
    protected void handleDeleteResult(ActionEvent event) {
        Result selectedResult = resultTable.getSelectionModel().getSelectedItem();
        if (selectedResult == null) {
            AlertUtil.showError("Selection Error", "Please select a result to delete");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Deletion",
                "Are you sure you want to delete this result?"
        );

        if (confirmed) {
            try {
                resultService.deleteResult(selectedResult.getId());
                AlertUtil.showInfo("Success", "Result deleted successfully!");
                loadResults();
                resetForm();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to delete result: " + e.getMessage());
            }
        }
    }

    @FXML
    protected void handleCancel(ActionEvent event) {
        resetForm();
    }

    @FXML
    protected void handleRefresh(ActionEvent event) {
        loadAllData();
        loadResults();
    }

    private void handleTableSelection(Result selectedResult) {
        if (selectedResult != null) {
            studentCombo.setValue(getStudentDisplayValue(selectedResult.getStudentId()));
            subjectCombo.setValue(getSubjectDisplayValue(selectedResult.getSubjectId()));
            termCombo.setValue(getTermDisplayValue(selectedResult.getTermId()));
            sessionCombo.setValue(selectedResult.getSessionName());
            classCombo.setValue(getClassDisplayValue(selectedResult.getClassId()));
            marksObtainedSpinner.getValueFactory().setValue(selectedResult.getMarksObtained());
            totalMarksSpinner.getValueFactory().setValue(selectedResult.getTotalMarks());

            isEditing = true;
            createResultButton.setDisable(true);
            updateResultButton.setDisable(false);
            deleteResultButton.setDisable(false);
        } else {
            resetForm();
        }
    }

    private void calculateGrade() {
        double marks = marksObtainedSpinner.getValue();
        double total = totalMarksSpinner.getValue();
        if (total > 0) {
            double percentage = (marks / total) * 100;
            String grade = calculateGrade(percentage);
            gradeLabel.setText("Grade: " + grade + " (" + String.format("%.1f%%", percentage) + ")");
        } else {
            gradeLabel.setText("Grade: N/A");
        }
    }

    private String calculateGrade(double percentage) {
        if (percentage >= 90) return "A+";
        if (percentage >= 80) return "A";
        if (percentage >= 70) return "B+";
        if (percentage >= 60) return "B";
        if (percentage >= 50) return "C";
        if (percentage >= 40) return "D";
        return "F";
    }

    private void loadResults() {
        try {
            resultList.clear();
            resultList.addAll(resultService.getAllResults());
            resultTable.setItems(resultList);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to load results: " + e.getMessage());
        }
    }

    private void clearForm() {
        studentCombo.setValue(null);
        subjectCombo.setValue(null);
        termCombo.setValue(null);
        sessionCombo.setValue(null);
        classCombo.setValue(null);
        marksObtainedSpinner.getValueFactory().setValue(0.0);
        totalMarksSpinner.getValueFactory().setValue(100.0);
        gradeLabel.setText("Grade: N/A");
    }

    private void resetForm() {
        clearForm();
        isEditing = false;
        createResultButton.setDisable(false);
        updateResultButton.setDisable(true);
        deleteResultButton.setDisable(true);
        resultTable.getSelectionModel().clearSelection();
    }

    // Helper methods to get IDs from display values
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

    private int getSubjectIdByName(String subjectDisplay) {
        if (subjectDisplay == null) return 0;
        try {
            var subjects = subjectService.getAllSubjects();
            for (var subject : subjects) {
                String display = subject.getSubjectName() + " (" + subject.getSubjectCode() + ")";
                if (subjectDisplay.equals(display)) {
                    return subject.getId();
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return 0;
    }

    private int getTermIdByName(String termDisplay) {
        if (termDisplay == null) return 0;
        try {
            var terms = termService.getAllTerms();
            for (var term : terms) {
                String display = term.getTermName() + " - " + term.getSessionName();
                if (termDisplay.equals(display)) {
                    return term.getId();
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

    private int getClassIdByName(String classDisplay) {
        if (classDisplay == null) return 0;
        try {
            var classes = classService.getAllClasses();
            for (var clazz : classes) {
                String display = clazz.getClassName() + " (" + clazz.getClassCode() + ")";
                if (classDisplay.equals(display)) {
                    return clazz.getId();
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return 0;
    }

    // Helper methods to get display values from IDs
    private String getStudentDisplayValue(int studentId) {
        try {
            var students = studentService.getAllStudents();
            for (var student : students) {
                if (student.getId() == studentId) {
                    return student.getFirstName() + " " + student.getLastName() + " (" + student.getStudentId() + ")";
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return null;
    }

    private String getSubjectDisplayValue(int subjectId) {
        try {
            var subjects = subjectService.getAllSubjects();
            for (var subject : subjects) {
                if (subject.getId() == subjectId) {
                    return subject.getSubjectName() + " (" + subject.getSubjectCode() + ")";
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return null;
    }

    private String getTermDisplayValue(int termId) {
        try {
            var terms = termService.getAllTerms();
            for (var term : terms) {
                if (term.getId() == termId) {
                    return term.getTermName() + " - " + term.getSessionName();
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return null;
    }

    private String getClassDisplayValue(int classId) {
        try {
            var classes = classService.getAllClasses();
            for (var clazz : classes) {
                if (clazz.getId() == classId) {
                    return clazz.getClassName() + " (" + clazz.getClassCode() + ")";
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return null;
    }
}