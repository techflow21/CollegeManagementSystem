package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Term;
import com.college.collegemanagementsystem.service.SessionService;
import com.college.collegemanagementsystem.service.TermService;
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

public class TermController implements Initializable {
    @FXML
    private TextField termNameField;
    @FXML
    private ComboBox<String> sessionCombo;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
    @FXML
    private CheckBox activeCheckBox;
    @FXML
    private TableView<Term> termTable;
    @FXML
    private TableColumn<Term, String> termNameCol;
    @FXML
    private TableColumn<Term, String> sessionNameCol;
    @FXML
    private TableColumn<Term, String> startDateCol;
    @FXML
    private TableColumn<Term, String> endDateCol;
    @FXML
    private TableColumn<Term, Boolean> activeCol;
    @FXML
    private Button createTermButton;
    @FXML
    private Button updateTermButton;
    @FXML
    private Button deleteTermButton;

    private TermService termService = new TermService();
    private SessionService sessionService = new SessionService();
    private ObservableList<Term> termList = FXCollections.observableArrayList();
    private ObservableList<String> sessionNames = FXCollections.observableArrayList();
    private boolean isEditing = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadSessions();
        setupTableColumns();
        loadTerms();
        setupButtonStates();

        // Set up table selection listener
        termTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            handleTableSelection(newSelection);
        });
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

    private void setupTableColumns() {
        termNameCol.setCellValueFactory(new PropertyValueFactory<>("termName"));
        sessionNameCol.setCellValueFactory(new PropertyValueFactory<>("sessionName"));
        startDateCol.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        endDateCol.setCellValueFactory(new PropertyValueFactory<>("endDate"));
        activeCol.setCellValueFactory(new PropertyValueFactory<>("active"));
    }

    private void setupButtonStates() {
        updateTermButton.setDisable(true);
        deleteTermButton.setDisable(true);
    }

    @FXML
    protected void handleCreateTerm(ActionEvent event) {
        if (isEditing) {
            resetForm();
        }

        try {
            Term term = new Term();
            term.setTermName(termNameField.getText().trim());
            term.setSessionId(getSessionIdByName(sessionCombo.getValue()));
            term.setStartDate(startDatePicker.getValue());
            term.setEndDate(endDatePicker.getValue());
            term.setActive(activeCheckBox.isSelected());

            termService.createTerm(term);
            AlertUtil.showInfo("Success", "Term created successfully!");
            loadTerms();
            clearForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to create term: " + e.getMessage());
        }
    }

    @FXML
    protected void handleUpdateTerm(ActionEvent event) {
        Term selectedTerm = termTable.getSelectionModel().getSelectedItem();
        if (selectedTerm == null) {
            AlertUtil.showError("Selection Error", "Please select a term to update");
            return;
        }

        try {
            Term term = new Term();
            term.setId(selectedTerm.getId());
            term.setTermName(termNameField.getText().trim());
            term.setSessionId(getSessionIdByName(sessionCombo.getValue()));
            term.setStartDate(startDatePicker.getValue());
            term.setEndDate(endDatePicker.getValue());
            term.setActive(activeCheckBox.isSelected());

            termService.updateTerm(term);
            AlertUtil.showInfo("Success", "Term updated successfully!");
            loadTerms();
            resetForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to update term: " + e.getMessage());
        }
    }

    @FXML
    protected void handleDeleteTerm(ActionEvent event) {
        Term selectedTerm = termTable.getSelectionModel().getSelectedItem();
        if (selectedTerm == null) {
            AlertUtil.showError("Selection Error", "Please select a term to delete");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Deletion",
                "Are you sure you want to delete term '" + selectedTerm.getTermName() + "'?"
        );

        if (confirmed) {
            try {
                termService.deleteTerm(selectedTerm.getId());
                AlertUtil.showInfo("Success", "Term deleted successfully!");
                loadTerms();
                resetForm();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to delete term: " + e.getMessage());
            }
        }
    }

    @FXML
    protected void handleCancel(ActionEvent event) {
        resetForm();
    }

    @FXML
    protected void handleRefresh(ActionEvent event) {
        loadTerms();
        loadSessions();
    }

    private void handleTableSelection(Term selectedTerm) {
        if (selectedTerm != null) {
            termNameField.setText(selectedTerm.getTermName());
            sessionCombo.setValue(selectedTerm.getSessionName());
            startDatePicker.setValue(selectedTerm.getStartDate());
            endDatePicker.setValue(selectedTerm.getEndDate());
            activeCheckBox.setSelected(selectedTerm.isActive());

            isEditing = true;
            createTermButton.setDisable(true);
            updateTermButton.setDisable(false);
            deleteTermButton.setDisable(false);
        } else {
            resetForm();
        }
    }

    private void loadTerms() {
        try {
            termList.clear();
            termList.addAll(termService.getAllTerms());
            termTable.setItems(termList);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to load terms: " + e.getMessage());
        }
    }

    private void clearForm() {
        termNameField.clear();
        sessionCombo.setValue(null);
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);
        activeCheckBox.setSelected(false);
    }

    private void resetForm() {
        clearForm();
        isEditing = false;
        createTermButton.setDisable(false);
        updateTermButton.setDisable(true);
        deleteTermButton.setDisable(true);
        termTable.getSelectionModel().clearSelection();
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
}