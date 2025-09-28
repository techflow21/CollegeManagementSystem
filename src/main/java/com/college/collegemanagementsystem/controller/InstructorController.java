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
    private TableView<Instructor> teacherTable;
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
    private Button createTeacherButton;
    @FXML
    private Button updateTeacherButton;
    @FXML
    private Button deleteTeacherButton;

    private InstructorService teacherService = new InstructorService();
    private SubjectService subjectService = new SubjectService();
    private ObservableList<Instructor> teacherList = FXCollections.observableArrayList();
    private ObservableList<String> subjectNames = FXCollections.observableArrayList();
    private boolean isEditing = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupGenderCombo();
        loadSubjects();
        setupTableColumns();
        loadTeachers();
        setupButtonStates();

        // Set up table selection listener
        teacherTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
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
        updateTeacherButton.setDisable(true);
        deleteTeacherButton.setDisable(true);
    }

    @FXML
    protected void handleCreateTeacher(ActionEvent event) {
        if (isEditing) {
            resetForm();
        }

        try {
            Instructor teacher = new Instructor();
            teacher.setTeacherId(teacherIdField.getText().trim());
            teacher.setFirstName(firstNameField.getText().trim());
            teacher.setLastName(lastNameField.getText().trim());
            teacher.setDateOfBirth(dobPicker.getValue());
            teacher.setGender(genderCombo.getValue());
            teacher.setAddress(addressField.getText().trim());
            teacher.setPhone(phoneField.getText().trim());
            teacher.setEmail(emailField.getText().trim());
            teacher.setSubjectId(getSubjectIdByName(subjectCombo.getValue()));

            teacherService.createTeacher(teacher);
            AlertUtil.showInfo("Success", "Teacher created successfully!");
            loadTeachers();
            clearForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to create teacher: " + e.getMessage());
        }
    }

    @FXML
    protected void handleUpdateTeacher(ActionEvent event) {
        Instructor selectedTeacher = teacherTable.getSelectionModel().getSelectedItem();
        if (selectedTeacher == null) {
            AlertUtil.showError("Selection Error", "Please select a teacher to update");
            return;
        }

        try {
            Instructor teacher = new Instructor();
            teacher.setId(selectedTeacher.getId());
            teacher.setTeacherId(teacherIdField.getText().trim());
            teacher.setFirstName(firstNameField.getText().trim());
            teacher.setLastName(lastNameField.getText().trim());
            teacher.setDateOfBirth(dobPicker.getValue());
            teacher.setGender(genderCombo.getValue());
            teacher.setAddress(addressField.getText().trim());
            teacher.setPhone(phoneField.getText().trim());
            teacher.setEmail(emailField.getText().trim());
            teacher.setSubjectId(getSubjectIdByName(subjectCombo.getValue()));

            teacherService.updateTeacher(teacher);
            AlertUtil.showInfo("Success", "Teacher updated successfully!");
            loadTeachers();
            resetForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to update teacher: " + e.getMessage());
        }
    }

    @FXML
    protected void handleDeleteTeacher(ActionEvent event) {
        Instructor selectedTeacher = teacherTable.getSelectionModel().getSelectedItem();
        if (selectedTeacher == null) {
            AlertUtil.showError("Selection Error", "Please select a teacher to delete");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Deletion",
                "Are you sure you want to delete teacher '" + selectedTeacher.getFirstName() + " " + selectedTeacher.getLastName() + "'?"
        );

        if (confirmed) {
            try {
                teacherService.deleteTeacher(selectedTeacher.getId());
                AlertUtil.showInfo("Success", "Teacher deleted successfully!");
                loadTeachers();
                resetForm();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to delete teacher: " + e.getMessage());
            }
        }
    }

    @FXML
    protected void handleCancel(ActionEvent event) {
        resetForm();
    }

    @FXML
    protected void handleRefresh(ActionEvent event) {
        loadTeachers();
        loadSubjects();
    }

    private void handleTableSelection(Instructor selectedTeacher) {
        if (selectedTeacher != null) {
            teacherIdField.setText(selectedTeacher.getTeacherId());
            firstNameField.setText(selectedTeacher.getFirstName());
            lastNameField.setText(selectedTeacher.getLastName());
            dobPicker.setValue(selectedTeacher.getDateOfBirth());
            genderCombo.setValue(selectedTeacher.getGender());
            addressField.setText(selectedTeacher.getAddress());
            phoneField.setText(selectedTeacher.getPhone());
            emailField.setText(selectedTeacher.getEmail());
            subjectCombo.setValue(selectedTeacher.getSubjectName());

            isEditing = true;
            createTeacherButton.setDisable(true);
            updateTeacherButton.setDisable(false);
            deleteTeacherButton.setDisable(false);
        } else {
            resetForm();
        }
    }

    private void loadTeachers() {
        try {
            teacherList.clear();
            teacherList.addAll(teacherService.getAllTeachers());
            teacherTable.setItems(teacherList);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to load teachers: " + e.getMessage());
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
        createTeacherButton.setDisable(false);
        updateTeacherButton.setDisable(true);
        deleteTeacherButton.setDisable(true);
        teacherTable.getSelectionModel().clearSelection();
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