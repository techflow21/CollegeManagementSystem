// src/main/java/com/college/collegemanagementsystem/controller/InstructorController.java
package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Instructor;
import com.college.collegemanagementsystem.service.InstructorService;
import com.college.collegemanagementsystem.service.SubjectService;
import com.college.collegemanagementsystem.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class InstructorController implements Initializable {
    @FXML
    private TextField teacherIdField;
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
    private ComboBox<String> subjectCombo;
    @FXML
    private TableView<Instructor> instructorTable; // Changed from teacherTable
    @FXML
    private TableColumn<Instructor, String> teacherIdCol;
    @FXML
    private TableColumn<Instructor, String> firstNameCol;
    @FXML
    private TableColumn<Instructor, String> lastNameCol;
    @FXML
    private TableColumn<Instructor, String> subjectNameCol;
    @FXML
    private TableColumn<Instructor, String> createdAtCol;
    @FXML
    private Button createInstructorButton; // Changed from createTeacherButton
    @FXML
    private Button updateInstructorButton; // Changed from updateTeacherButton
    @FXML
    private Button deleteInstructorButton; // Changed from deleteTeacherButton

    private InstructorService instructorService = new InstructorService(); // Changed from teacherService
    private SubjectService subjectService = new SubjectService();
    private ObservableList<Instructor> instructorList = FXCollections.observableArrayList(); // Changed from teacherList
    private ObservableList<String> subjectNames = FXCollections.observableArrayList();
    private boolean isEditing = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupGenderCombo();
        loadSubjects();
        setupTableColumns();
        loadInstructors(); // Changed from loadTeachers
        setupButtonStates();

        // Set up table selection listener
        instructorTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            handleTableSelection(newSelection);
        });
    }

    private void setupGenderCombo() {
        genderCombo.setItems(FXCollections.observableArrayList("Male", "Female", "Other"));
    }

    private void loadSubjects() {
        try {
            subjectNames.clear();
            var subjects = subjectService.getAllSubjects();
            for (var subject : subjects) {
                subjectNames.add(subject.getSubjectName());
            }
            subjectCombo.setItems(subjectNames);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load subjects: " + e.getMessage());
        }
    }

    private void setupTableColumns() {
        teacherIdCol.setCellValueFactory(new PropertyValueFactory<>("teacherId"));
        firstNameCol.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameCol.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        subjectNameCol.setCellValueFactory(new PropertyValueFactory<>("subjectName"));
        createdAtCol.setCellValueFactory(new PropertyValueFactory<>("createdAt"));
    }

    private void setupButtonStates() {
        updateInstructorButton.setDisable(true); // Changed from updateTeacherButton
        deleteInstructorButton.setDisable(true); // Changed from deleteTeacherButton
    }

    @FXML
    protected void handleCreateInstructor(ActionEvent event) { // Changed from handleCreateTeacher
        if (isEditing) {
            resetForm();
        }

        try {
            Instructor instructor = new Instructor(); // Changed from teacher
            instructor.setTeacherId(teacherIdField.getText().trim());
            instructor.setFirstName(firstNameField.getText().trim());
            instructor.setLastName(lastNameField.getText().trim());
            instructor.setDateOfBirth(dobPicker.getValue());
            instructor.setGender(genderCombo.getValue());
            instructor.setAddress(addressField.getText().trim());
            instructor.setPhone(phoneField.getText().trim());
            instructor.setEmail(emailField.getText().trim());
            instructor.setSubjectId(getSubjectIdByName(subjectCombo.getValue()));

            instructorService.createInstructor(instructor); // Changed from createTeacher
            AlertUtil.showInfo("Success", "Instructor created successfully!"); // Changed message
            loadInstructors(); // Changed from loadTeachers
            clearForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to create instructor: " + e.getMessage()); // Changed message
        }
    }

    @FXML
    protected void handleUpdateInstructor(ActionEvent event) { // Changed from handleUpdateTeacher
        Instructor selectedInstructor = instructorTable.getSelectionModel().getSelectedItem(); // Changed from teacherTable
        if (selectedInstructor == null) {
            AlertUtil.showError("Selection Error", "Please select an instructor to update"); // Changed message
            return;
        }

        try {
            Instructor instructor = new Instructor(); // Changed from teacher
            instructor.setId(selectedInstructor.getId());
            instructor.setTeacherId(teacherIdField.getText().trim());
            instructor.setFirstName(firstNameField.getText().trim());
            instructor.setLastName(lastNameField.getText().trim());
            instructor.setDateOfBirth(dobPicker.getValue());
            instructor.setGender(genderCombo.getValue());
            instructor.setAddress(addressField.getText().trim());
            instructor.setPhone(phoneField.getText().trim());
            instructor.setEmail(emailField.getText().trim());
            instructor.setSubjectId(getSubjectIdByName(subjectCombo.getValue()));

            instructorService.updateInstructor(instructor); // Changed from updateTeacher
            AlertUtil.showInfo("Success", "Instructor updated successfully!"); // Changed message
            loadInstructors(); // Changed from loadTeachers
            resetForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to update instructor: " + e.getMessage()); // Changed message
        }
    }

    @FXML
    protected void handleDeleteInstructor(ActionEvent event) { // Changed from handleDeleteTeacher
        Instructor selectedInstructor = instructorTable.getSelectionModel().getSelectedItem(); // Changed from teacherTable
        if (selectedInstructor == null) {
            AlertUtil.showError("Selection Error", "Please select an instructor to delete"); // Changed message
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Deletion",
                "Are you sure you want to delete instructor '" + selectedInstructor.getFirstName() + " " + selectedInstructor.getLastName() + "'?" // Changed message
        );

        if (confirmed) {
            try {
                instructorService.deleteInstructor(selectedInstructor.getId()); // Changed from deleteTeacher
                AlertUtil.showInfo("Success", "Instructor deleted successfully!"); // Changed message
                loadInstructors(); // Changed from loadTeachers
                resetForm();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to delete instructor: " + e.getMessage()); // Changed message
            }
        }
    }

    @FXML
    protected void handleCancel(ActionEvent event) {
        resetForm();
    }

    @FXML
    protected void handleRefresh(ActionEvent event) {
        loadInstructors(); // Changed from loadTeachers
        loadSubjects();
    }

    private void handleTableSelection(Instructor selectedInstructor) { // Changed from selectedTeacher
        if (selectedInstructor != null) {
            teacherIdField.setText(selectedInstructor.getTeacherId());
            firstNameField.setText(selectedInstructor.getFirstName());
            lastNameField.setText(selectedInstructor.getLastName());
            dobPicker.setValue(selectedInstructor.getDateOfBirth());
            genderCombo.setValue(selectedInstructor.getGender());
            addressField.setText(selectedInstructor.getAddress());
            phoneField.setText(selectedInstructor.getPhone());
            emailField.setText(selectedInstructor.getEmail());
            subjectCombo.setValue(selectedInstructor.getSubjectName());

            isEditing = true;
            createInstructorButton.setDisable(true); // Changed from createTeacherButton
            updateInstructorButton.setDisable(false); // Changed from updateTeacherButton
            deleteInstructorButton.setDisable(false); // Changed from deleteTeacherButton
        } else {
            resetForm();
        }
    }

    private void loadInstructors() { // Changed from loadTeachers
        try {
            instructorList.clear(); // Changed from teacherList
            instructorList.addAll(instructorService.getAllInstructors()); // Changed from getAllTeachers
            instructorTable.setItems(instructorList); // Changed from teacherTable
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to load instructors: " + e.getMessage()); // Changed message
        }
    }

    private void clearForm() {
        teacherIdField.clear();
        firstNameField.clear();
        lastNameField.clear();
        dobPicker.setValue(null);
        genderCombo.setValue(null);
        addressField.clear();
        phoneField.clear();
        emailField.clear();
        subjectCombo.setValue(null);
    }

    private void resetForm() {
        clearForm();
        isEditing = false;
        createInstructorButton.setDisable(false); // Changed from createTeacherButton
        updateInstructorButton.setDisable(true); // Changed from updateTeacherButton
        deleteInstructorButton.setDisable(true); // Changed from deleteTeacherButton
        instructorTable.getSelectionModel().clearSelection(); // Changed from teacherTable
    }

    private int getSubjectIdByName(String subjectName) {
        if (subjectName == null || subjectName.isEmpty()) return 0;
        try {
            var subjects = subjectService.getAllSubjects();
            for (var subject : subjects) {
                if (subjectName.equals(subject.getSubjectName())) {
                    return subject.getId();
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return 0;
    }
}