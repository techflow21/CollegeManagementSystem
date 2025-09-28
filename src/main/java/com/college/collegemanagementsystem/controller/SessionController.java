package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.Session;
import com.college.collegemanagementsystem.service.SessionService;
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

public class SessionController implements Initializable {
    @FXML
    private TextField sessionNameField;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
    @FXML
    private CheckBox activeCheckBox;
    @FXML
    private TableView<Session> sessionTable;
    @FXML
    private TableColumn<Session, String> sessionNameCol;
    @FXML
    private TableColumn<Session, String> startDateCol;
    @FXML
    private TableColumn<Session, String> endDateCol;
    @FXML
    private TableColumn<Session, Boolean> activeCol;
    @FXML
    private Button createSessionButton;
    @FXML
    private Button updateSessionButton;
    @FXML
    private Button deleteSessionButton;

    private SessionService sessionService = new SessionService();
    private ObservableList<Session> sessionList = FXCollections.observableArrayList();
    private boolean isEditing = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTableColumns();
        loadSessions();
        setupButtonStates();

        // Set up table selection listener
        sessionTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            handleTableSelection(newSelection);
        });
    }

    private void setupTableColumns() {
        sessionNameCol.setCellValueFactory(new PropertyValueFactory<>("sessionName"));
        startDateCol.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        endDateCol.setCellValueFactory(new PropertyValueFactory<>("endDate"));
        activeCol.setCellValueFactory(new PropertyValueFactory<>("active"));
    }

    private void setupButtonStates() {
        updateSessionButton.setDisable(true);
        deleteSessionButton.setDisable(true);
    }

    @FXML
    protected void handleCreateSession(ActionEvent event) {
        if (isEditing) {
            resetForm();
        }

        try {
            Session session = new Session();
            session.setSessionName(sessionNameField.getText().trim());
            session.setStartDate(startDatePicker.getValue());
            session.setEndDate(endDatePicker.getValue());
            session.setActive(activeCheckBox.isSelected());

            sessionService.createSession(session);
            AlertUtil.showInfo("Success", "Session created successfully!");
            loadSessions();
            clearForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to create session: " + e.getMessage());
        }
    }

    @FXML
    protected void handleUpdateSession(ActionEvent event) {
        Session selectedSession = sessionTable.getSelectionModel().getSelectedItem();
        if (selectedSession == null) {
            AlertUtil.showError("Selection Error", "Please select a session to update");
            return;
        }

        try {
            Session session = new Session();
            session.setId(selectedSession.getId());
            session.setSessionName(sessionNameField.getText().trim());
            session.setStartDate(startDatePicker.getValue());
            session.setEndDate(endDatePicker.getValue());
            session.setActive(activeCheckBox.isSelected());

            sessionService.updateSession(session);
            AlertUtil.showInfo("Success", "Session updated successfully!");
            loadSessions();
            resetForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to update session: " + e.getMessage());
        }
    }

    @FXML
    protected void handleDeleteSession(ActionEvent event) {
        Session selectedSession = sessionTable.getSelectionModel().getSelectedItem();
        if (selectedSession == null) {
            AlertUtil.showError("Selection Error", "Please select a session to delete");
            return;
        }

        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Deletion",
                "Are you sure you want to delete session '" + selectedSession.getSessionName() + "'?"
        );

        if (confirmed) {
            try {
                sessionService.deleteSession(selectedSession.getId());
                AlertUtil.showInfo("Success", "Session deleted successfully!");
                loadSessions();
                resetForm();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to delete session: " + e.getMessage());
            }
        }
    }

    @FXML
    protected void handleCancel(ActionEvent event) {
        resetForm();
    }

    @FXML
    protected void handleRefresh(ActionEvent event) {
        loadSessions();
    }

    private void handleTableSelection(Session selectedSession) {
        if (selectedSession != null) {
            sessionNameField.setText(selectedSession.getSessionName());
            startDatePicker.setValue(selectedSession.getStartDate());
            endDatePicker.setValue(selectedSession.getEndDate());
            activeCheckBox.setSelected(selectedSession.isActive());

            isEditing = true;
            createSessionButton.setDisable(true);
            updateSessionButton.setDisable(false);
            deleteSessionButton.setDisable(false);
        } else {
            resetForm();
        }
    }

    private void loadSessions() {
        try {
            sessionList.clear();
            sessionList.addAll(sessionService.getAllSessions());
            sessionTable.setItems(sessionList);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to load sessions: " + e.getMessage());
        }
    }

    private void clearForm() {
        sessionNameField.clear();
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);
        activeCheckBox.setSelected(false);
    }

    private void resetForm() {
        clearForm();
        isEditing = false;
        createSessionButton.setDisable(false);
        updateSessionButton.setDisable(true);
        deleteSessionButton.setDisable(true);
        sessionTable.getSelectionModel().clearSelection();
    }
}