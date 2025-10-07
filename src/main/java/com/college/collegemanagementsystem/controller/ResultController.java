// src/main/java/com/college/collegemanagementsystem/controller/ResultController.java
package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Result;
import com.college.collegemanagementsystem.model.ResultRow;
import com.college.collegemanagementsystem.model.Student;
import com.college.collegemanagementsystem.model.Subject;
import com.college.collegemanagementsystem.service.*;
import com.college.collegemanagementsystem.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class ResultController implements Initializable {
    @FXML
    private ComboBox<String> classCombo;
    @FXML
    private Button loadResultsButton;
    @FXML
    private Button saveAllButton;
    @FXML
    private Button refreshButton;
    @FXML
    private TableView<ResultRow> resultsTable;
    @FXML
    private TableColumn<ResultRow, String> studentIdCol;
    @FXML
    private TableColumn<ResultRow, String> studentNameCol;
    @FXML
    private TableColumn<ResultRow, String> subjectCol;
    @FXML
    private TableColumn<ResultRow, String> testCol;
    @FXML
    private TableColumn<ResultRow, String> caCol;
    @FXML
    private TableColumn<ResultRow, String> examCol;
    @FXML
    private TableColumn<ResultRow, String> totalCol;
    @FXML
    private TableColumn<ResultRow, String> gradeCol;
    @FXML
    private TableColumn<ResultRow, Void> actionsCol;
    @FXML
    private Label totalStudentsLabel;
    @FXML
    private Label averageScoreLabel;
    @FXML
    private Label passRateLabel;
    @FXML
    private Button exportButton;

    private ClassService classService = new ClassService();
    private StudentService studentService = new StudentService();
    private SubjectService subjectService = new SubjectService();
    private ResultService resultService = new ResultService();
    private TermService termService = new TermService();
    private SessionService sessionService = new SessionService();

    private ObservableList<String> classNames = FXCollections.observableArrayList();
    private ObservableList<ResultRow> resultRows = FXCollections.observableArrayList();
    private Map<Integer, Map<Integer, Result>> existingResults = new HashMap<>();
    private int selectedClassId = 0;
    private int currentTermId = 0;
    private int currentSessionId = 0;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupClassCombo();
        setupTableColumns();
        setupButtonStates();
        loadClasses();
        loadCurrentTermAndSession();
    }

    private void setupClassCombo() {
        classCombo.setItems(classNames);
    }

    // In your StudentController.java, add this method:
    private void setupTableColumns() {
        studentIdCol.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        studentNameCol.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        subjectCol.setCellValueFactory(new PropertyValueFactory<>("subjectName"));

        // Test column with proper formatting
        testCol.setCellValueFactory(new PropertyValueFactory<>("test"));
        testCol.setCellFactory(new Callback<TableColumn<ResultRow, String>, TableCell<ResultRow, String>>() {
            @Override
            public TableCell<ResultRow, String> call(TableColumn<ResultRow, String> param) {
                return new EditingCell();
            }
        });

        // CA column with proper formatting
        caCol.setCellValueFactory(new PropertyValueFactory<>("ca"));
        caCol.setCellFactory(new Callback<TableColumn<ResultRow, String>, TableCell<ResultRow, String>>() {
            @Override
            public TableCell<ResultRow, String> call(TableColumn<ResultRow, String> param) {
                return new EditingCell();
            }
        });

        // Exam column with proper formatting
        examCol.setCellValueFactory(new PropertyValueFactory<>("exam"));
        examCol.setCellFactory(new Callback<TableColumn<ResultRow, String>, TableCell<ResultRow, String>>() {
            @Override
            public TableCell<ResultRow, String> call(TableColumn<ResultRow, String> param) {
                return new EditingCell();
            }
        });

        // Total column
        totalCol.setCellValueFactory(new PropertyValueFactory<>("total"));

        // Grade column
        gradeCol.setCellValueFactory(new PropertyValueFactory<>("grade"));

        // Action column
        actionsCol.setCellFactory(new Callback<TableColumn<ResultRow, Void>, TableCell<ResultRow, Void>>() {
            @Override
            public TableCell<ResultRow, Void> call(TableColumn<ResultRow, Void> param) {
                return new TableCell<ResultRow, Void>() {
                    private final HBox container = new HBox(5);
                    private final Button viewButton = createActionButton("👁", "view-button");
                    private final Button editButton = createActionButton("✏", "edit-button");
                    private final Button deleteButton = createActionButton("🗑", "delete-button");

                    {
                        container.setAlignment(Pos.CENTER);
                        container.setPadding(new Insets(2));
                        container.getChildren().addAll(viewButton, editButton, deleteButton);
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);

                        if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                            setGraphic(null);
                        } else {
                            ResultRow resultRow = getTableView().getItems().get(getIndex());
                            if (resultRow == null) {
                                setGraphic(null);
                            } else {
                                viewButton.setOnAction(e -> handleViewResult(resultRow));
                                editButton.setOnAction(e -> handleEditResult(resultRow));
                                deleteButton.setOnAction(e -> handleDeleteResult(resultRow));
                                setGraphic(container);
                            }
                        }
                    }
                };
            }
        });
    }

    // Update your saveAllResults method to format values before saving:
    private void saveAllResults() throws BusinessException, DatabaseException {
        for (ResultRow resultRow : resultRows) {
            try {
                // Format input values before saving
                resultRow.formatInputValues();

                double test = parseDouble(resultRow.getTest());
                double ca = parseDouble(resultRow.getCa());
                double exam = parseDouble(resultRow.getExam());
                double total = test + ca + exam;

                String grade = calculateGrade(total);

                Result result = new Result();
                result.setStudentId(getStudentIdByStudentId(resultRow.getStudentId()));
                result.setSubjectId(resultRow.getSubjectId());
                result.setTermId(resultRow.getTermId());
                result.setSessionId(resultRow.getSessionId());
                result.setClassId(resultRow.getClassId());
                result.setMarksObtained(total);
                result.setTotalMarks(100.0);
                result.setGrade(grade);

                if (resultRow.getResultId() > 0) {
                    // Update existing result
                    result.setId(resultRow.getResultId());
                    resultService.updateResult(result);
                } else {
                    // Create new result
                    resultService.createResult(result);
                }

                // Update the row with calculated values
                resultRow.setTotal(String.format("%.1f", total));
                resultRow.setGrade(grade);

            } catch (NumberFormatException e) {
                throw new BusinessException("Invalid number format in results for student " + resultRow.getStudentName());
            }
        }

        // Refresh the table to show updated grades
        resultsTable.refresh();
    }


    // In your ResultController.java, replace the cell factory setup with this corrected version:
    /*private void setupTableColumns() {
        studentIdCol.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        studentNameCol.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        subjectCol.setCellValueFactory(new PropertyValueFactory<>("subjectName"));

        // Test column - bind to test property (String) - FIXED
        testCol.setCellValueFactory(new PropertyValueFactory<ResultRow, String>("test"));
        testCol.setCellFactory(new Callback<TableColumn<ResultRow, String>, TableCell<ResultRow, String>>() {
            @Override
            public TableCell<ResultRow, String> call(TableColumn<ResultRow, String> param) {
                return new EditingCell();
            }
        });

        // CA column - bind to ca property (String) - FIXED
        caCol.setCellValueFactory(new PropertyValueFactory<ResultRow, String>("ca"));
        caCol.setCellFactory(new Callback<TableColumn<ResultRow, String>, TableCell<ResultRow, String>>() {
            @Override
            public TableCell<ResultRow, String> call(TableColumn<ResultRow, String> param) {
                return new EditingCell();
            }
        });

        // Exam column - bind to exam property (String) - FIXED
        examCol.setCellValueFactory(new PropertyValueFactory<ResultRow, String>("exam"));
        examCol.setCellFactory(new Callback<TableColumn<ResultRow, String>, TableCell<ResultRow, String>>() {
            @Override
            public TableCell<ResultRow, String> call(TableColumn<ResultRow, String> param) {
                return new EditingCell();
            }
        });

        // Total column - bind to total property (String)
        totalCol.setCellValueFactory(new PropertyValueFactory<>("total"));

        // Grade column - bind to grade property (String)
        gradeCol.setCellValueFactory(new PropertyValueFactory<>("grade"));

        // Action column with buttons - FIXED with proper generic typing
        actionsCol.setCellFactory(new Callback<TableColumn<ResultRow, Void>, TableCell<ResultRow, Void>>() {
            @Override
            public TableCell<ResultRow, Void> call(TableColumn<ResultRow, Void> param) {
                return new TableCell<ResultRow, Void>() {
                    private final HBox container = new HBox(5);
                    private final Button viewButton = createActionButton("👁", "view-button");
                    private final Button editButton = createActionButton("✏", "edit-button");
                    private final Button deleteButton = createActionButton("🗑", "delete-button");

                    {
                        container.setAlignment(Pos.CENTER);
                        container.setPadding(new Insets(2));
                        container.getChildren().addAll(viewButton, editButton, deleteButton);
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);

                        if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                            setGraphic(null);
                        } else {
                            ResultRow resultRow = getTableView().getItems().get(getIndex());
                            if (resultRow == null) {
                                setGraphic(null);
                            } else {
                                viewButton.setOnAction(e -> handleViewResult(resultRow));
                                editButton.setOnAction(e -> handleEditResult(resultRow));
                                deleteButton.setOnAction(e -> handleDeleteResult(resultRow));
                                setGraphic(container);
                            }
                        }
                    }
                };
            }
        });
    }
*/

    private Button createActionButton(String text, String styleClass) {
        Button button = new Button(text);
        button.getStyleClass().addAll("action-button", styleClass);
        button.setMinWidth(30);
        button.setMaxWidth(40);
        return button;
    }

    private void setupButtonStates() {
        saveAllButton.setDisable(true);
        exportButton.setDisable(true);
    }

    private void loadClasses() {
        try {
            classNames.clear();
            var classes = classService.getAllClasses();
            for (var clazz : classes) {
                classNames.add(clazz.getClassName() + " (" + clazz.getClassCode() + ")");
            }
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load classes: " + e.getMessage());
        }
    }

    private void loadCurrentTermAndSession() {
        try {
            // Get current active term and session
            var terms = termService.getActiveTerms();
            if (!terms.isEmpty()) {
                currentTermId = terms.get(0).getId();
            }

            var sessions = sessionService.getActiveSessions();
            if (!sessions.isEmpty()) {
                currentSessionId = sessions.get(0).getId();
            }
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load current term/session: " + e.getMessage());
        }
    }

    @FXML
    protected void handleLoadResults(ActionEvent event) {
        String selectedClass = classCombo.getValue();
        if (selectedClass == null || selectedClass.isEmpty()) {
            AlertUtil.showError("Selection Error", "Please select a class");
            return;
        }

        try {
            selectedClassId = getClassIdByName(selectedClass);
            if (selectedClassId <= 0) {
                throw new BusinessException("Invalid class selection");
            }

            loadResultsForClass(selectedClassId);
            saveAllButton.setDisable(false);
            exportButton.setDisable(false);
            updateSummary();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to load results: " + e.getMessage());
        }
    }

    @FXML
    protected void handleSaveAllResults(ActionEvent event) {
        if (resultRows.isEmpty()) {
            AlertUtil.showError("Data Error", "No results to save");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Save",
                "Are you sure you want to save all results for this class?\nThis will overwrite any existing results."
        );

        if (confirmed) {
            try {
                saveAllResults();
                AlertUtil.showInfo("Success", "All results saved successfully!");
                updateSummary();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to save results: " + e.getMessage());
            }
        }
    }

    @FXML
    protected void handleRefresh(ActionEvent event) {
        if (selectedClassId > 0) {
            try {
                loadResultsForClass(selectedClassId);
                updateSummary();
            } catch (BusinessException | DatabaseException e) {
                AlertUtil.showError("Error", "Failed to refresh results: " + e.getMessage());
            }
        } else {
            loadClasses();
            loadCurrentTermAndSession();
        }
    }

    @FXML
    protected void handleExportResults(ActionEvent event) {
        AlertUtil.showInfo("Export Results", "Export functionality would be implemented here.\nResults would be exported to Excel/PDF format.");
    }

    private void handleViewResult(ResultRow resultRow) {
        showResultDetails(resultRow, "View Result");
    }

    private void handleEditResult(ResultRow resultRow) {
        showResultDetails(resultRow, "Edit Result");
    }

    private void handleDeleteResult(ResultRow resultRow) {
        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Deletion",
                "Are you sure you want to delete result for student " +
                        resultRow.getStudentName() + " in " + resultRow.getSubjectName() + "?"
        );

        if (confirmed) {
            try {
                resultService.deleteResult(resultRow.getResultId());
                AlertUtil.showInfo("Success", "Result deleted successfully!");
                loadResultsForClass(selectedClassId);
                updateSummary();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to delete result: " + e.getMessage());
            }
        }
    }

    private void showResultDetails(ResultRow resultRow, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/result-details.fxml"));
            VBox root = loader.load();

            ResultDetailsController controller = loader.getController();
            controller.setResultRow(resultRow);
            controller.setTitle(title);

            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle(title);
            dialog.setHeaderText("Student Result Details");
            dialog.getDialogPane().setContent(root);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            dialog.getDialogPane().setMinWidth(500);
            dialog.getDialogPane().setMinHeight(400);

            dialog.showAndWait();

        } catch (Exception e) {
            AlertUtil.showError("Error", "Could not load result details: " + e.getMessage());
        }
    }

    private void loadResultsForClass(int classId) throws BusinessException, DatabaseException {
        resultRows.clear();
        existingResults.clear();

        // Get students in the class
        List<Student> students = studentService.getStudentsByClass(classId);
        if (students.isEmpty()) {
            AlertUtil.showInfo("No Students", "No students found in the selected class");
            return;
        }

        // Get subjects for the class (assuming all students take same subjects)
        List<Subject> subjects = subjectService.getSubjectsByClass(classId);

        // Load existing results for each student-subject combination
        for (Student student : students) {
            Map<Integer, Result> studentResults = new HashMap<>();

            for (Subject subject : subjects) {
                try {
                    Result existingResult = resultService.getResultByStudentSubjectTermSession(
                            student.getId(), subject.getId(), currentTermId, currentSessionId
                    );
                    if (existingResult != null) {
                        studentResults.put(subject.getId(), existingResult);
                    }
                } catch (Exception e) {
                    // No existing result, will create new one
                }
            }

            existingResults.put(student.getId(), studentResults);
        }

        // Create result rows for display
        for (Student student : students) {
            Map<Integer, Result> studentResults = existingResults.get(student.getId());

            for (Subject subject : subjects) {
                Result existingResult = studentResults != null ? studentResults.get(subject.getId()) : null;

                ResultRow resultRow = new ResultRow();
                resultRow.setStudentId(student.getStudentId());
                resultRow.setStudentName(student.getFirstName() + " " + student.getLastName());
                resultRow.setSubjectId(subject.getId());
                resultRow.setSubjectName(subject.getSubjectName());
                resultRow.setClassId(classId);
                resultRow.setTermId(currentTermId);
                resultRow.setSessionId(currentSessionId);

                if (existingResult != null) {
                    resultRow.setResultId(existingResult.getId());
                    resultRow.setTest(String.valueOf(existingResult.getMarksObtained() * 0.1)); // Assuming test is 10% of total
                    resultRow.setCa(String.valueOf(existingResult.getMarksObtained() * 0.3));   // Assuming CA is 30% of total
                    resultRow.setExam(String.valueOf(existingResult.getMarksObtained() * 0.6)); // Assuming exam is 60% of total
                    resultRow.setTotal(String.valueOf(existingResult.getMarksObtained()));
                    resultRow.setGrade(existingResult.getGrade());
                } else {
                    resultRow.setTest("0");
                    resultRow.setCa("0");
                    resultRow.setExam("0");
                    resultRow.setTotal("0");
                    resultRow.setGrade("F");
                }

                resultRows.add(resultRow);
            }
        }

        resultsTable.setItems(resultRows);
    }


    /*private void saveAllResults() throws BusinessException, DatabaseException {
        for (ResultRow resultRow : resultRows) {
            try {
                double test = parseDouble(resultRow.getTest());
                double ca = parseDouble(resultRow.getCa());
                double exam = parseDouble(resultRow.getExam());
                double total = test + ca + exam;

                String grade = calculateGrade(total);

                Result result = new Result();
                result.setStudentId(getStudentIdByStudentId(resultRow.getStudentId()));
                result.setSubjectId(resultRow.getSubjectId());
                result.setTermId(resultRow.getTermId());
                result.setSessionId(resultRow.getSessionId());
                result.setClassId(resultRow.getClassId());
                result.setMarksObtained(total);
                result.setTotalMarks(100.0);
                result.setGrade(grade);

                if (resultRow.getResultId() > 0) {
                    // Update existing result
                    result.setId(resultRow.getResultId());
                    resultService.updateResult(result);
                } else {
                    // Create new result
                    resultService.createResult(result);
                }

                // Update the row with calculated values
                resultRow.setTotal(String.valueOf(total));
                resultRow.setGrade(grade);

            } catch (NumberFormatException e) {
                throw new BusinessException("Invalid number format in results for student " + resultRow.getStudentName());
            }
        }

        // Refresh the table to show updated grades
        resultsTable.refresh();
    }
*/
    private void updateSummary() {
        int totalStudents = resultRows.size();
        double totalScore = 0;
        int passedStudents = 0;

        for (ResultRow row : resultRows) {
            try {
                double score = parseDouble(row.getTotal());
                totalScore += score;
                if (score >= 40) { // Pass mark is 40%
                    passedStudents++;
                }
            } catch (NumberFormatException e) {
                // Skip invalid scores
            }
        }

        double averageScore = totalStudents > 0 ? totalScore / totalStudents : 0;
        double passRate = totalStudents > 0 ? (passedStudents * 100.0) / totalStudents : 0;

        totalStudentsLabel.setText("Total Students: " + totalStudents);
        averageScoreLabel.setText(String.format("Class Average: %.1f%%", averageScore));
        passRateLabel.setText(String.format("Pass Rate: %.1f%%", passRate));
    }

    private int getClassIdByName(String className) throws DatabaseException {
        if (className == null || className.isEmpty()) return 0;
        var classes = classService.getAllClasses();
        for (var clazz : classes) {
            String displayClass = clazz.getClassName() + " (" + clazz.getClassCode() + ")";
            if (className.equals(displayClass)) {
                return clazz.getId();
            }
        }
        return 0;
    }

    private int getStudentIdByStudentId(String studentId) throws DatabaseException {
        var students = studentService.getAllStudents();
        for (var student : students) {
            if (studentId.equals(student.getStudentId())) {
                return student.getId();
            }
        }
        return 0;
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


    // Make sure your EditingCell class is properly defined inside ResultController.java:
    private static class EditingCell extends TableCell<ResultRow, String> {
        private TextField textField;

        public EditingCell() {
            textField = new TextField();
            textField.setMinWidth(60);

            textField.setOnAction(evt -> {
                commitEdit(textField.getText());
            });

            textField.focusedProperty().addListener((obs, wasFocused, isNowFocused) -> {
                if (!isNowFocused) {
                    commitEdit(textField.getText());
                }
            });
        }

        @Override
        public void startEdit() {
            super.startEdit();
            if (textField != null) {
                textField.setText(getString());
                setGraphic(textField);
                setText(null);
            }
        }

        @Override
        public void cancelEdit() {
            super.cancelEdit();
            setText(getString());
            setGraphic(null);
        }

        @Override
        public void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            if (empty) {
                setText(null);
                setGraphic(null);
            } else {
                if (isEditing()) {
                    if (textField != null) {
                        textField.setText(getString());
                    }
                    setText(null);
                    setGraphic(textField);
                } else {
                    setText(getString());
                    setGraphic(null);
                }
            }
        }

        public void commitEdit(String newText) {
            if (newText != null && !newText.isEmpty()) {
                try {
                    double value = Double.parseDouble(newText);
                    if (value < 0 || value > 100) {
                        AlertUtil.showError("Validation Error", "Marks must be between 0 and 100");
                        return;
                    }
                } catch (NumberFormatException e) {
                    AlertUtil.showError("Validation Error", "Please enter a valid number");
                    return;
                }
            }

            // Update the item in the table
            if (!isEditing() && !newText.equals(getItem())) {
                super.commitEdit(newText);

                // Update calculated fields (total and grade)
                ResultRow resultRow = getTableView().getItems().get(getIndex());
                if (resultRow != null) {
                    resultRow.updateCalculatedFields();
                    getTableView().refresh(); // Refresh to show updated total and grade
                }
            }
        }

        private String getString() {
            return getItem() == null ? "" : getItem();
        }
    }
}


/*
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
        if (percentage >= 75) return "A";
        if (percentage >= 70) return "B";
        if (percentage >= 60) return "C";
        if (percentage >= 50) return "D";
        if (percentage >= 40) return "E";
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
}*/
