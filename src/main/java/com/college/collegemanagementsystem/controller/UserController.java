package com.college.collegemanagementsystem.controller;

import com.college.collegemanagementsystem.exception.BusinessException;
import com.college.collegemanagementsystem.exception.DatabaseException;
import com.college.collegemanagementsystem.model.User;
import com.college.collegemanagementsystem.service.UserService;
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

public class UserController implements Initializable {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private ComboBox<String> roleCombo;
    @FXML
    private TableView<User> userTable;
    @FXML
    private TableColumn<User, String> usernameCol;
    @FXML
    private TableColumn<User, String> roleCol;
    @FXML
    private TableColumn<User, String> createdAtCol;
    @FXML
    private Button createUserButton;
    @FXML
    private Button updateUserButton;
    @FXML
    private Button deleteUserButton;

    private UserService userService = new UserService();
    private ObservableList<User> userList = FXCollections.observableArrayList();
    private boolean isEditing = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupRoleCombo();
        setupTableColumns();
        loadUsers();
        setupButtonStates();

        // Set up table selection listener
        userTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            handleTableSelection(newSelection);
        });
    }

    private void setupRoleCombo() {
        roleCombo.setItems(FXCollections.observableArrayList("ADMIN", "USER"));
    }

    private void setupTableColumns() {
        usernameCol.setCellValueFactory(new PropertyValueFactory<>("username"));
        roleCol.setCellValueFactory(new PropertyValueFactory<>("role"));
        createdAtCol.setCellValueFactory(new PropertyValueFactory<>("createdAt"));
    }

    private void setupButtonStates() {
        updateUserButton.setDisable(true);
        deleteUserButton.setDisable(true);
    }

    @FXML
    protected void handleCreateUser(ActionEvent event) {
        if (isEditing) {
            resetForm();
        }

        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        String role = roleCombo.getValue();

        try {
            // Validate inputs
            if (username.isEmpty()) {
                AlertUtil.showError("Validation Error", "Username is required");
                return;
            }
            if (password.isEmpty()) {
                AlertUtil.showError("Validation Error", "Password is required");
                return;
            }
            if (!password.equals(confirmPassword)) {
                AlertUtil.showError("Validation Error", "Passwords do not match");
                return;
            }
            if (role == null) {
                AlertUtil.showError("Validation Error", "Please select a role");
                return;
            }

            User user = new User();
            user.setUsername(username);
            user.setRole(role);

            userService.createUser(user, password);
            AlertUtil.showInfo("Success", "User created successfully!");
            loadUsers();
            clearForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to create user: " + e.getMessage());
        }
    }

    @FXML
    protected void handleUpdateUser(ActionEvent event) {
        User selectedUser = userTable.getSelectionModel().getSelectedItem();
        if (selectedUser == null) {
            AlertUtil.showError("Selection Error", "Please select a user to update");
            return;
        }

        String username = usernameField.getText().trim();
        String role = roleCombo.getValue();

        try {
            // Validate inputs
            if (username.isEmpty()) {
                AlertUtil.showError("Validation Error", "Username is required");
                return;
            }
            if (role == null) {
                AlertUtil.showError("Validation Error", "Please select a role");
                return;
            }

            User user = new User();
            user.setId(selectedUser.getId());
            user.setUsername(username);
            user.setRole(role);

            userService.updateUser(user);
            AlertUtil.showInfo("Success", "User updated successfully!");
            loadUsers();
            resetForm();

        } catch (BusinessException e) {
            AlertUtil.showError("Business Error", e.getMessage());
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to update user: " + e.getMessage());
        }
    }

    @FXML
    protected void handleDeleteUser(ActionEvent event) {
        User selectedUser = userTable.getSelectionModel().getSelectedItem();
        if (selectedUser == null) {
            AlertUtil.showError("Selection Error", "Please select a user to delete");
            return;
        }

        // Prevent deleting current user (if this were implemented)
        // For now, just confirm deletion
        boolean confirmed = AlertUtil.showConfirmation(
                "Confirm Deletion",
                "Are you sure you want to delete user '" + selectedUser.getUsername() + "'?"
        );

        if (confirmed) {
            try {
                userService.deleteUser(selectedUser.getId());
                AlertUtil.showInfo("Success", "User deleted successfully!");
                loadUsers();
                resetForm();
            } catch (BusinessException e) {
                AlertUtil.showError("Business Error", e.getMessage());
            } catch (DatabaseException e) {
                AlertUtil.showError("Database Error", "Failed to delete user: " + e.getMessage());
            }
        }
    }

    @FXML
    protected void handleCancel(ActionEvent event) {
        resetForm();
    }

    @FXML
    protected void handleRefresh(ActionEvent event) {
        loadUsers();
    }

    // This method handles table selection (replaces the mouseClicked approach)
    private void handleTableSelection(User selectedUser) {
        if (selectedUser != null) {
            usernameField.setText(selectedUser.getUsername());
            passwordField.clear();
            confirmPasswordField.clear();
            roleCombo.setValue(selectedUser.getRole());

            isEditing = true;
            createUserButton.setDisable(true);
            updateUserButton.setDisable(false);
            deleteUserButton.setDisable(false);
        } else {
            // No selection
            resetForm();
        }
    }

    private void loadUsers() {
        try {
            userList.clear();
            userList.addAll(userService.getAllUsers());
            userTable.setItems(userList);
        } catch (DatabaseException e) {
            AlertUtil.showError("Database Error", "Failed to load users: " + e.getMessage());
        }
    }

    private void clearForm() {
        usernameField.clear();
        passwordField.clear();
        confirmPasswordField.clear();
        roleCombo.setValue(null);
    }

    private void resetForm() {
        clearForm();
        isEditing = false;
        createUserButton.setDisable(false);
        updateUserButton.setDisable(true);
        deleteUserButton.setDisable(true);
        userTable.getSelectionModel().clearSelection();
    }
}