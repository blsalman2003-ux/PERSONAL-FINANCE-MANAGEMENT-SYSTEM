package controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.event.ActionEvent;
import javafx.stage.Stage;
import logic.AuthService;

public class LoginController {

    @FXML private TextField     email;
    @FXML private PasswordField password;

    @FXML
    private void handleLogin(ActionEvent event) {
        String e = email.getText().trim();
        String p = password.getText();

        if (e.isEmpty() || p.isEmpty()) {
            showAlert("Validation", "Please enter email and password.", Alert.AlertType.WARNING);
            return;
        }
        if (AuthService.login(e, p)) {
            loadScene("/finance2/Dashboard.fxml", event);
        } else {
            showAlert("Login Failed", "Invalid email or password.", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void goToSignUp(ActionEvent event) {
        loadScene("/finance2/SignUp.fxml", event);
    }

    private void loadScene(String fxml, ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxml));
            Stage stage = (Stage) ((Button) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void showAlert(String title, String msg, Alert.AlertType type) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setContentText(msg);
        a.showAndWait();
    }
}
