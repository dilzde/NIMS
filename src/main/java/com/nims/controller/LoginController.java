package com.nims.controller;

import com.nims.service.AuthService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * LoginController - controls the login screen.
 *
 * When the user clicks Sign In, this controller:
 * 1. Reads the username and password fields.
 * 2. Calls AuthService.login() to check the credentials.
 * 3. If login works, loads the dashboard screen.
 * 4. If login fails, shows a red error message.
 */
public class LoginController {

    @FXML private TextField     usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label         errorLabel;

    private final AuthService authService = new AuthService();

    @FXML
    public void handleLogin() {
        errorLabel.setText(""); // Clear any previous error

        String username = usernameField.getText();
        String password = passwordField.getText();

        try {
            authService.login(username, password);
            loadDashboard();
        } catch (Exception e) {
            // Show the error message in red under the form
            errorLabel.setText(e.getMessage());
        }
    }

    private void loadDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/nims/views/dashboard.fxml")
            );
            Scene scene = new Scene(loader.load(), 900, 600);
            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setScene(scene);
            stage.setResizable(true);
            stage.setTitle("NIMS - Dashboard");
        } catch (Exception e) {
            errorLabel.setText("Could not load dashboard: " + e.getMessage());
        }
    }
}