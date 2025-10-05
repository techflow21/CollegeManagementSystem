package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Class;
import com.college.collegemanagementsystem.service.ClassService;
import com.college.collegemanagementsystem.service.InstructorService; // Changed from TeacherService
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

public class ClassController implements Initializable {
    @FXML
    private TextField classNameField;
    @FXML
    private TextField classCodeField;
    @FXML
    private ComboBox<String> teacherCombo; // Changed from instructorCombo
    @FXML
    private TableView<Class> classTable;
    @FXML
    private TableColumn<Class, String> classNameCol;
    @FXML
    private TableColumn<Class, String> classCodeCol;
    @FXML
    private TableColumn<Class, String> teacherNameCol; // Changed from instructorNameCol
    @FXML
    private Button createClassButton;
    @FXML
    private Button updateClassButton;
    @FXML
    private Button deleteClassButton;

    private ClassService classService = new ClassService();
    private InstructorService instructorService = new InstructorService(); // Changed from teacherService
    private ObservableList<Class> classList = FXCollections.observableArrayList();
    private ObservableList<String> instructorNames = FXCollections.observableArrayList(); // Changed from teacherNames
    private boolean isEditing = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadInstructors(); // Changed from loadTeachers
        setupTableColumns();
        loadClasses();
        setupButtonStates();

        // Set up table selection listener
        classTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            handleTableSelection(newSelection);
        });
    }

    private void loadInstructors() { // Changed from loadTeachers
        try {
            instructorNames.clear(); // Changed from teacherNames
            instructorNames.add("None"); // Changed from teacherNames
            var instructors = instructorService.getAllInstructors(); // Changed from teacherService.getAllTeachers()
            for (var instructor : instructors) { // Changed from teacher
                instructorNames.add(instructor.getFirstName() + " " + instructor.getLastName()); // Changed from teacher
            }
            teacherCombo.setItems(instructorNames); // Changed from instructorNames
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Could not load instructors: " + e.getMessage()); // Changed message
        }
    }

    private void setupTableColumns() {
        classNameCol.setCellValueFactory(new PropertyValueFactory<>("className"));
        classCodeCol.setCellValueFactory(new PropertyValueFactory<>("classCode"));
        teacherNameCol.setCellValueFactory(new PropertyValueFactory<>("teacherName")); // Changed from instructorName
    }

    private void setupButtonStates() {
        updateClassButton.setDisable(true);
        deleteClassButton.setDisable(true);
    }

    @FXML
    protected void handleCreateClass(ActionEvent event) {
        if (isEditing) {
            resetForm();
        }

        try {
            Class clazz = new Class();
            clazz.setClassName(classNameField.getText().trim());
            clazz.setClassCode(classCodeField.getText().trim());
            clazz.setTeacherId(getInstructorIdByName(teacherCombo.getValue())); // Changed from getTeacherIdByName

            classService.createClass(clazz);
            AlertUtil.showInfo("Success", "Class created successfully!");
            loadClasses();
            clearForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to create class: " + e.getMessage());
        }
    }

    @FXML
    protected void handleUpdateClass(ActionEvent event) {
        Class selectedClass = classTable.getSelectionModel().getSelectedItem();
        if (selectedClass == null) {
            AlertUtil.showError("Selection Error", "Please select a class to update");
            return;
        }

        try {
            Class clazz = new Class();
            clazz.setId(selectedClass.getId());
            clazz.setClassName(classNameField.getText().trim());
            clazz.setClassCode(classCodeField.getText().trim());
            clazz.setTeacherId(getInstructorIdByName(teacherCombo.getValue())); // Changed from getTeacherIdByName

            classService.updateClass(clazz);
            AlertUtil.showInfo("Success", "Class updated successfully!");
            loadClasses();
            resetForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to update class: " + e.getMessage());
        }
    }

    @FXML
    protected void handleDeleteClass(ActionEvent event) {
        Class selectedClass = classTable.getSelectionModel().getSelectedItem();
        if (selectedClass == null) {
            AlertUtil.showError("Selection Error", "Please select a class to delete");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Deletion",
                "Are you sure you want to delete class '" + selectedClass.getClassName() + "'?"
        );

        if (confirmed) {
            try {
                classService.deleteClass(selectedClass.getId());
                AlertUtil.showInfo("Success", "Class deleted successfully!");
                loadClasses();
                resetForm();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to delete class: " + e.getMessage());
            }
        }
    }

    @FXML
    protected void handleCancel(ActionEvent event) {
        resetForm();
    }

    @FXML
    protected void handleRefresh(ActionEvent event) {
        loadClasses();
        loadInstructors(); // Changed from loadTeachers
    }

    private void handleTableSelection(Class selectedClass) {
        if (selectedClass != null) {
            classNameField.setText(selectedClass.getClassName());
            classCodeField.setText(selectedClass.getClassCode());
            teacherCombo.setValue(selectedClass.getTeacherName()); // Changed from instructorName

            isEditing = true;
            createClassButton.setDisable(true);
            updateClassButton.setDisable(false);
            deleteClassButton.setDisable(false);
        } else {
            resetForm();
        }
    }

    private void loadClasses() {
        try {
            classList.clear();
            classList.addAll(classService.getAllClasses());
            classTable.setItems(classList);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to load classes: " + e.getMessage());
        }
    }

    private void clearForm() {
        classNameField.clear();
        classCodeField.clear();
        teacherCombo.setValue(null); // Changed from instructorCombo
    }

    private void resetForm() {
        clearForm();
        isEditing = false;
        createClassButton.setDisable(false);
        updateClassButton.setDisable(true);
        deleteClassButton.setDisable(true);
        classTable.getSelectionModel().clearSelection();
    }

    private int getInstructorIdByName(String instructorName) { // Changed from getTeacherIdByName
        if (instructorName == null || "None".equals(instructorName)) return 0;
        try {
            var instructors = instructorService.getAllInstructors(); // Changed from teacherService.getAllTeachers()
            for (var instructor : instructors) { // Changed from teacher
                if (instructorName.equals(instructor.getFirstName() + " " + instructor.getLastName())) { // Changed from teacher
                    return instructor.getId(); // Changed from teacher
                }
            }
        } catch (DatabaseException e) {
            // Handle error
        }
        return 0;
    }
}