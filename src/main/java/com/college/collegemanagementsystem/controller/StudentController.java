package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Student;
import com.college.collegemanagementsystem.service.ClassService;
import com.college.collegemanagementsystem.service.StudentService;
import com.college.collegemanagementsystem.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class StudentController implements Initializable {
    @FXML
    private TextField studentIdField;
    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;
    @FXML
    private DatePicker dobPicker;
    @FXML
    private ComboBox<String> genderCombo;
    @FXML
    private TextField addressField;
    @FXML
    private TextField phoneField;
    @FXML
    private TextField emailField;
    @FXML
    private ComboBox<String> classCombo;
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
    private TableColumn<Student, String> createdAtCol;
    @FXML
    private Button createStudentButton;
    @FXML
    private Button updateStudentButton;
    @FXML
    private Button deleteStudentButton;

    private StudentService studentService = new StudentService();
    private ClassService classService = new ClassService();
    private ObservableList<Student> studentList = FXCollections.observableArrayList();
    private ObservableList<String> classNames = FXCollections.observableArrayList();
    private boolean isEditing = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupGenderCombo();
        loadClasses();
        setupTableColumns();
        loadStudents();
        setupButtonStates();

        // Set up table selection listener
        studentTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            handleTableSelection(newSelection);
        });
    }

    private void setupGenderCombo() {
        genderCombo.setItems(FXCollections.observableArrayList("Male", "Female", "Other"));
    }

    private void loadClasses() {
        try {
            classNames.clear();
            var classes = classService.getAllClasses();
            for (var clazz : classes) {
                classNames.add(clazz.getClassName());
            }
            classCombo.setItems(classNames);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load classes: " + e.getMessage());
        }
    }

    private void setupTableColumns() {
        studentIdCol.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        firstNameCol.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameCol.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        classNameCol.setCellValueFactory(new PropertyValueFactory<>("className"));
        createdAtCol.setCellValueFactory(new PropertyValueFactory<>("createdAt"));
    }

    private void setupButtonStates() {
        updateStudentButton.setDisable(true);
        deleteStudentButton.setDisable(true);
    }

    @FXML
    protected void handleCreateStudent(ActionEvent event) {
        if (isEditing) {
            resetForm();
        }

        try {
            Student student = new Student();
            student.setStudentId(studentIdField.getText().trim());
            student.setFirstName(firstNameField.getText().trim());
            student.setLastName(lastNameField.getText().trim());
            student.setDateOfBirth(dobPicker.getValue());
            student.setGender(genderCombo.getValue());
            student.setAddress(addressField.getText().trim());
            student.setPhone(phoneField.getText().trim());
            student.setEmail(emailField.getText().trim());
            student.setClassId(getClassIdByName(classCombo.getValue()));

            studentService.createStudent(student);
            AlertUtil.showInfo("Success", "Student created successfully!");
            loadStudents();
            clearForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to create student: " + e.getMessage());
        }
    }

    @FXML
    protected void handleUpdateStudent(ActionEvent event) {
        Student selectedStudent = studentTable.getSelectionModel().getSelectedItem();
        if (selectedStudent == null) {
            AlertUtil.showError("Selection Error", "Please select a student to update");
            return;
        }

        try {
            Student student = new Student();
            student.setId(selectedStudent.getId());
            student.setStudentId(studentIdField.getText().trim());
            student.setFirstName(firstNameField.getText().trim());
            student.setLastName(lastNameField.getText().trim());
            student.setDateOfBirth(dobPicker.getValue());
            student.setGender(genderCombo.getValue());
            student.setAddress(addressField.getText().trim());
            student.setPhone(phoneField.getText().trim());
            student.setEmail(emailField.getText().trim());
            student.setClassId(getClassIdByName(classCombo.getValue()));

            studentService.updateStudent(student);
            AlertUtil.showInfo("Success", "Student updated successfully!");
            loadStudents();
            resetForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to update student: " + e.getMessage());
        }
    }

    @FXML
    protected void handleDeleteStudent(ActionEvent event) {
        Student selectedStudent = studentTable.getSelectionModel().getSelectedItem();
        if (selectedStudent == null) {
            AlertUtil.showError("Selection Error", "Please select a student to delete");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Deletion",
                "Are you sure you want to delete student '" + selectedStudent.getFirstName() + " " + selectedStudent.getLastName() + "'?"
        );

        if (confirmed) {
            try {
                studentService.deleteStudent(selectedStudent.getId());
                AlertUtil.showInfo("Success", "Student deleted successfully!");
                loadStudents();
                resetForm();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to delete student: " + e.getMessage());
            }
        }
    }

    @FXML
    protected void handleCancel(ActionEvent event) {
        resetForm();
    }

    @FXML
    protected void handleRefresh(ActionEvent event) {
        loadStudents();
        loadClasses();
    }

    @FXML
    protected void handleViewStudentDetails(ActionEvent event) {
        Student selectedStudent = studentTable.getSelectionModel().getSelectedItem();
        if (selectedStudent == null) {
            AlertUtil.showError("Selection Error", "Please select a student to view details");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/student-details.fxml"));
            Parent root = loader.load();

            StudentDetailsController controller = loader.getController();
            controller.setStudent(selectedStudent);

            Stage detailsStage = new Stage();
            detailsStage.setScene(new Scene(root));
            detailsStage.setTitle("Student Details - " + selectedStudent.getFirstName() + " " + selectedStudent.getLastName());
            detailsStage.setMinWidth(600);
            detailsStage.setMinHeight(700);
            detailsStage.show();
        } catch (IOException e) {
            AlertUtil.showError("Navigation Error", "Could not load student details: " + e.getMessage());
        }
    }

        private void handleTableSelection (Student selectedStudent){
            if (selectedStudent != null) {
                studentIdField.setText(selectedStudent.getStudentId());
                firstNameField.setText(selectedStudent.getFirstName());
                lastNameField.setText(selectedStudent.getLastName());
                dobPicker.setValue(selectedStudent.getDateOfBirth());
                genderCombo.setValue(selectedStudent.getGender());
                addressField.setText(selectedStudent.getAddress());
                phoneField.setText(selectedStudent.getPhone());
                emailField.setText(selectedStudent.getEmail());
                classCombo.setValue(selectedStudent.getClassName());

                isEditing = true;
                createStudentButton.setDisable(true);
                updateStudentButton.setDisable(false);
                deleteStudentButton.setDisable(false);
            } else {
                resetForm();
            }
        }

        private void loadStudents () {
            try {
                studentList.clear();
                studentList.addAll(studentService.getAllStudents());
                studentTable.setItems(studentList);
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to load students: " + e.getMessage());
            }
        }

        private void clearForm () {
            studentIdField.clear();
            firstNameField.clear();
            lastNameField.clear();
            dobPicker.setValue(null);
            genderCombo.setValue(null);
            addressField.clear();
            phoneField.clear();
            emailField.clear();
            classCombo.setValue(null);
        }

        private void resetForm () {
            clearForm();
            isEditing = false;
            createStudentButton.setDisable(false);
            updateStudentButton.setDisable(true);
            deleteStudentButton.setDisable(true);
            studentTable.getSelectionModel().clearSelection();
        }

        private int getClassIdByName (String className){
            if (className == null || className.isEmpty()) return 0;
            try {
                var classes = classService.getAllClasses();
                for (var clazz : classes) {
                    if (className.equals(clazz.getClassName())) {
                        return clazz.getId();
                    }
                }
            } catch (DatabaseException e) {
                // Handle error
            }
            return 0;
        }
    }