// src/main/java/com/college/collegemanagementsystem/controller/StudentController.java
package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Student;
import com.college.collegemanagementsystem.service.ClassService;
import com.college.collegemanagementsystem.service.StudentService;
import com.college.collegemanagementsystem.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;
import java.util.function.Consumer;

public class StudentController {
    @FXML
    private TextField searchField;
    @FXML
    private Button addStudentButton;
    @FXML
    private TableView<Student> studentTable;
    @FXML
    private TableColumn<Student, String> studentIdCol;
    @FXML
    private TableColumn<Student, String> firstNameCol;
    @FXML
    private TableColumn<Student, String> lastNameCol;
    @FXML
    private TableColumn<Student, String> classNameCol;
    @FXML
    private TableColumn<Student, String> emailCol;
    @FXML
    private TableColumn<Student, Void> actionCol;
    @FXML
    private Pagination pagination;

    private StudentService studentService = new StudentService();
    private ClassService classService = new ClassService();
    private ObservableList<Student> masterStudentList = FXCollections.observableArrayList();
    private FilteredList<Student> filteredStudentList;
    private SortedList<Student> sortedStudentList;
    private static final int PAGE_SIZE = 10;

    @FXML
    public void initialize() {
        setupTableColumns();
        setupSearch();
        setupPagination();
        setupSorting();
        loadStudents(); // Load students after all setup is complete
    }

    private void setupTableColumns() {
        studentIdCol.setCellValueFactory(cellData -> cellData.getValue().studentIdProperty());
        firstNameCol.setCellValueFactory(cellData -> cellData.getValue().firstNameProperty());
        lastNameCol.setCellValueFactory(cellData -> cellData.getValue().lastNameProperty());
        classNameCol.setCellValueFactory(cellData -> cellData.getValue().classNameProperty());
        emailCol.setCellValueFactory(cellData -> cellData.getValue().emailProperty());

        // Action column with View, Edit, Delete buttons
        actionCol.setCellFactory(param -> new TableCell<Student, Void>() {
            private final HBox container = new HBox(5);
            private final Button viewButton = createActionButton("👁 View", "view-button");
            private final Button editButton = createActionButton("✏ Edit", "edit-button");
            private final Button deleteButton = createActionButton("🗑 Delete", "delete-button");

            {
                container.setAlignment(Pos.CENTER);
                container.setPadding(new Insets(2));
                container.getChildren().addAll(viewButton, editButton, deleteButton);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                // Critical fix: Check if the row is empty or index is invalid
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    try {
                        Student student = getTableView().getItems().get(getIndex());
                        if (student == null) {
                            setGraphic(null);
                        } else {
                            viewButton.setOnAction(e -> handleViewStudent(student));
                            editButton.setOnAction(e -> handleEditStudent(student));
                            deleteButton.setOnAction(e -> handleDeleteStudent(student));
                            setGraphic(container);
                        }
                    } catch (IndexOutOfBoundsException e) {
                        setGraphic(null);
                    }
                }
            }
        });
    }

    private Button createActionButton(String text, String styleClass) {
        Button button = new Button(text);
        button.getStyleClass().addAll("action-button", styleClass);
        button.setMinWidth(70);
        button.setMaxWidth(90);
        return button;
    }

    @FXML
    protected void handleAddStudent(ActionEvent event) {
        showStudentModal(null, "Add Student");
    }

    private void handleViewStudent(Student student) {
        showStudentModal(student, "View Student");
    }

    private void handleEditStudent(Student student) {
        showStudentModal(student, "Edit Student");
    }

    private void handleDeleteStudent(Student student) {
        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Deletion",
                "Are you sure you want to delete student '" + student.getFirstName() + " " + student.getLastName() + "'?"
        );

        if (confirmed) {
            try {
                studentService.deleteStudent(student.getId());
                AlertUtil.showInfo("Success", "Student deleted successfully!");
                loadStudents();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to delete student: " + e.getMessage());
            }
        }
    }

    private void showStudentModal(Student student, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/student-form.fxml"));
            Parent root = loader.load();

            StudentFormController controller = loader.getController();
            controller.setStudent(student);
            controller.setClassService(classService);

            // Use Consumer<Void> instead of custom interface
            controller.setOnSaveCallback(new Consumer<Void>() {
                @Override
                public void accept(Void aVoid) {
                    loadStudents();
                }
            });

            Stage modalStage = new Stage();
            modalStage.initModality(Modality.APPLICATION_MODAL);
            modalStage.initStyle(StageStyle.DECORATED);
            modalStage.setTitle(title);
            Scene modalScene = new Scene(root);
            modalScene.getStylesheets().add(getClass().getResource("/styles/style.css").toExternalForm());
            modalStage.setScene(modalScene);
            modalStage.setMinWidth(520);
            modalStage.setMinHeight(620);
            modalStage.setWidth(800);
            modalStage.setHeight(760);
            modalStage.setResizable(true);

            if (studentTable != null && studentTable.getScene() != null && studentTable.getScene().getWindow() instanceof Stage owner) {
                modalStage.initOwner(owner);
            }

            modalStage.showAndWait();

        } catch (IOException e) {
            AlertUtil.showError("Error", "Could not load student form: " + e.getMessage());
        }
    }

    private void setupSearch() {
        // Initialize filtered list with master list
        filteredStudentList = new FilteredList<>(masterStudentList, p -> true);

        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredStudentList.setPredicate(student -> {
                if (newValue == null || newValue.isEmpty()) {
                    return true;
                }

                String lowerCaseFilter = newValue.toLowerCase();

                return student.getStudentId().toLowerCase().contains(lowerCaseFilter) ||
                        student.getFirstName().toLowerCase().contains(lowerCaseFilter) ||
                        student.getLastName().toLowerCase().contains(lowerCaseFilter) ||
                        (student.getClassName() != null && student.getClassName().toLowerCase().contains(lowerCaseFilter)) ||
                        (student.getEmail() != null && student.getEmail().toLowerCase().contains(lowerCaseFilter));
            });

            // Reset pagination when search changes
            pagination.setCurrentPageIndex(0);
            updateTable();
        });
    }

    private void setupPagination() {
        pagination.currentPageIndexProperty().addListener((obs, oldVal, newVal) -> {
            updateTable();
        });
    }

    private void setupSorting() {
        // Initialize sorted list with filtered list
        sortedStudentList = new SortedList<>(filteredStudentList);
        sortedStudentList.comparatorProperty().bind(studentTable.comparatorProperty());

        // Set the sorted list as table items
        studentTable.setItems(sortedStudentList);
    }

    private void loadStudents() {
        try {
            masterStudentList.clear();
            masterStudentList.addAll(studentService.getAllStudents());

            // Reset search and pagination
            if (searchField != null) {
                searchField.clear();
            }
            if (pagination != null) {
                pagination.setCurrentPageIndex(0);
            }
            updateTable();

        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to load students: " + e.getMessage());
        }
    }

    private void updateTable() {
        // Safely check if filteredStudentList is initialized
        if (filteredStudentList == null) {
            return;
        }

        int currentPage = pagination.getCurrentPageIndex();
        int totalItems = filteredStudentList.size();
        int totalPages = (int) Math.ceil((double) totalItems / PAGE_SIZE);

        // Update pagination
        pagination.setPageCount(totalPages > 0 ? totalPages : 1);

        // Calculate from and to indices
        int fromIndex = currentPage * PAGE_SIZE;
        int toIndex = Math.min(fromIndex + PAGE_SIZE, totalItems);

        // Create page data
        ObservableList<Student> pageData = FXCollections.observableArrayList();
        if (fromIndex < totalItems) {
            pageData.addAll(filteredStudentList.subList(fromIndex, toIndex));
        }

        // Update table with page data
        studentTable.setItems(pageData);
    }

    @FXML
    protected void handleRefresh(ActionEvent event) {
        loadStudents();
    }
}