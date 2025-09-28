package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Subject;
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
import java.util.ResourceBundle;

public class SubjectController implements Initializable {
    @FXML
    private TextField subjectCodeField;
    @FXML
    private TextField subjectNameField;
    @FXML
    private TextArea descriptionArea;
    @FXML
    private Spinner<Integer> creditHoursSpinner;
    @FXML
    private TableView<Subject> subjectTable;
    @FXML
    private TableColumn<Subject, String> subjectCodeCol;
    @FXML
    private TableColumn<Subject, String> subjectNameCol;
    @FXML
    private TableColumn<Subject, String> creditHoursCol;
    @FXML
    private Button createSubjectButton;
    @FXML
    private Button updateSubjectButton;
    @FXML
    private Button deleteSubjectButton;

    private SubjectService subjectService = new SubjectService();
    private ObservableList<Subject> subjectList = FXCollections.observableArrayList();
    private boolean isEditing = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupCreditHoursSpinner();
        setupTableColumns();
        loadSubjects();
        setupButtonStates();

        // Set up table selection listener
        subjectTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            handleTableSelection(newSelection);
        });
    }

    private void setupCreditHoursSpinner() {
        SpinnerValueFactory<Integer> valueFactory =
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 10, 3);
        creditHoursSpinner.setValueFactory(valueFactory);
    }

    private void setupTableColumns() {
        subjectCodeCol.setCellValueFactory(new PropertyValueFactory<>("subjectCode"));
        subjectNameCol.setCellValueFactory(new PropertyValueFactory<>("subjectName"));
        creditHoursCol.setCellValueFactory(new PropertyValueFactory<>("creditHours"));
    }

    private void setupButtonStates() {
        updateSubjectButton.setDisable(true);
        deleteSubjectButton.setDisable(true);
    }

    @FXML
    protected void handleCreateSubject(ActionEvent event) {
        if (isEditing) {
            resetForm();
        }

        try {
            Subject subject = new Subject();
            subject.setSubjectCode(subjectCodeField.getText().trim());
            subject.setSubjectName(subjectNameField.getText().trim());
            subject.setDescription(descriptionArea.getText().trim());
            subject.setCreditHours(creditHoursSpinner.getValue());

            subjectService.createSubject(subject);
            AlertUtil.showInfo("Success", "Subject created successfully!");
            loadSubjects();
            clearForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to create subject: " + e.getMessage());
        }
    }

    @FXML
    protected void handleUpdateSubject(ActionEvent event) {
        Subject selectedSubject = subjectTable.getSelectionModel().getSelectedItem();
        if (selectedSubject == null) {
            AlertUtil.showError("Selection Error", "Please select a subject to update");
            return;
        }

        try {
            Subject subject = new Subject();
            subject.setId(selectedSubject.getId());
            subject.setSubjectCode(subjectCodeField.getText().trim());
            subject.setSubjectName(subjectNameField.getText().trim());
            subject.setDescription(descriptionArea.getText().trim());
            subject.setCreditHours(creditHoursSpinner.getValue());

            subjectService.updateSubject(subject);
            AlertUtil.showInfo("Success", "Subject updated successfully!");
            loadSubjects();
            resetForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to update subject: " + e.getMessage());
        }
    }

    @FXML
    protected void handleDeleteSubject(ActionEvent event) {
        Subject selectedSubject = subjectTable.getSelectionModel().getSelectedItem();
        if (selectedSubject == null) {
            AlertUtil.showError("Selection Error", "Please select a subject to delete");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Deletion",
                "Are you sure you want to delete subject '" + selectedSubject.getSubjectName() + "'?"
        );

        if (confirmed) {
            try {
                subjectService.deleteSubject(selectedSubject.getId());
                AlertUtil.showInfo("Success", "Subject deleted successfully!");
                loadSubjects();
                resetForm();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to delete subject: " + e.getMessage());
            }
        }
    }

    @FXML
    protected void handleCancel(ActionEvent event) {
        resetForm();
    }

    @FXML
    protected void handleRefresh(ActionEvent event) {
        loadSubjects();
    }

    private void handleTableSelection(Subject selectedSubject) {
        if (selectedSubject != null) {
            subjectCodeField.setText(selectedSubject.getSubjectCode());
            subjectNameField.setText(selectedSubject.getSubjectName());
            descriptionArea.setText(selectedSubject.getDescription());
            creditHoursSpinner.getValueFactory().setValue(selectedSubject.getCreditHours());

            isEditing = true;
            createSubjectButton.setDisable(true);
            updateSubjectButton.setDisable(false);
            deleteSubjectButton.setDisable(false);
        } else {
            resetForm();
        }
    }

    private void loadSubjects() {
        try {
            subjectList.clear();
            subjectList.addAll(subjectService.getAllSubjects());
            subjectTable.setItems(subjectList);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to load subjects: " + e.getMessage());
        }
    }

    private void clearForm() {
        subjectCodeField.clear();
        subjectNameField.clear();
        descriptionArea.clear();
        creditHoursSpinner.getValueFactory().setValue(3);
    }

    private void resetForm() {
        clearForm();
        isEditing = false;
        createSubjectButton.setDisable(false);
        updateSubjectButton.setDisable(true);
        deleteSubjectButton.setDisable(true);
        subjectTable.getSelectionModel().clearSelection();
    }
}