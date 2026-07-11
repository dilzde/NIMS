package com.nims.controller;

import com.nims.model.User;
import com.nims.service.UserService;
import com.nims.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.util.Optional;

public class UserController {

    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, String> colFullName;
    @FXML private TableColumn<User, String> colUsername;
    @FXML private TableColumn<User, String> colRole;

    @FXML private VBox formPanel;
    @FXML private TextField txtFullName;
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private ChoiceBox<String> roleBox;
    @FXML private Label formError;
    @FXML private Label statusLabel;

    private final UserService userService = new UserService();

    @FXML
    public void initialize() {
        if (!SessionManager.isManager()) {
            showError("Access denied. Managers only.");
            return;
        }

        colFullName.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getFullName()));
        colUsername.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getUsername()));
        colRole.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getRole()));

        formPanel.setVisible(false);
        formPanel.setManaged(false);

        loadUsers();
    }

    private void loadUsers() {
        userTable.setItems(FXCollections.observableArrayList(userService.getAllUsers()));
    }

    @FXML
    private void handleShowAddForm() {
        formPanel.setVisible(true);
        formPanel.setManaged(true);
        clearForm();
    }

    @FXML
    private void handleSave() {
        formError.setText("");
        try {
            userService.createUser(
                txtUsername.getText(), txtPassword.getText(),
                txtFullName.getText(), roleBox.getValue()
            );
            loadUsers();
            formPanel.setVisible(false);
            formPanel.setManaged(false);
            clearForm();
            statusLabel.setText("User created successfully.");
        } catch (Exception e) {
            formError.setText(e.getMessage());
        }
    }

    @FXML
    private void handleCancelForm() {
        formPanel.setVisible(false);
        formPanel.setManaged(false);
        clearForm();
    }

    private void clearForm() {
        txtFullName.clear();
        txtUsername.clear();
        txtPassword.clear();
        roleBox.setValue(null);
        formError.setText("");
    }

    @FXML
    private void handleChangeRole() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setText("Please select a user.");
            return;
        }

        ChoiceDialog<String> dialog = new ChoiceDialog<>("MANAGER", "MANAGER", "STAFF");
        dialog.setTitle("Change Role");
        dialog.setHeaderText("Change role for " + selected.getUsername());
        dialog.setContentText("Select new role:");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(newRole -> {
            try {
                userService.changeRole(selected.getUserId(), newRole);
                loadUsers();
                statusLabel.setText("Role updated successfully.");
            } catch (Exception e) {
                showError(e.getMessage());
            }
        });
    }

    @FXML
    private void handleResetPassword() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setText("Please select a user.");
            return;
        }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Reset Password");
        dialog.setHeaderText("Reset password for " + selected.getUsername());
        dialog.setContentText("Enter new password (min 6 chars):");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(newPassword -> {
            try {
                userService.resetPassword(selected.getUserId(), newPassword);
                statusLabel.setText("Password reset successfully.");
            } catch (Exception e) {
                showError(e.getMessage());
            }
        });
    }

    @FXML
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/nims/views/dashboard.fxml"));
            Stage stage = (Stage) userTable.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 900, 600));
            stage.setTitle("NIMS - Dashboard");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        alert.showAndWait();
    }
}
