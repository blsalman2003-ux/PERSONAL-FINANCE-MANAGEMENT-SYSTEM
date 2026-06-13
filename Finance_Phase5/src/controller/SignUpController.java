package controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.event.ActionEvent;
import javafx.stage.Stage;
import logic.AuthService;
import logic.HashUtil;
import model.User;

public class SignUpController {

    @FXML private TextField     firstName;
    @FXML private TextField     lastName;
    @FXML private TextField     email;
    @FXML private PasswordField password;
    @FXML private PasswordField confirmPassword;

    @FXML
    private void handleSignup(ActionEvent event) {
        String fn = firstName.getText().trim();
        String ln = lastName.getText().trim();
        String em = email.getText().trim();
        String pw = password.getText();
        String cp = confirmPassword.getText();

        if (fn.isEmpty() || ln.isEmpty() || em.isEmpty() || pw.isEmpty()) {
            showAlert("Validation", "All fields are required.", Alert.AlertType.WARNING);
            return;
        }
        if (!pw.equals(cp)) {
            showAlert("Validation", "Passwords do not match.", Alert.AlertType.WARNING);
            return;
        }
        if (AuthService.emailExists(em)) {
            showAlert("Validation", "An account with this email already exists.", Alert.AlertType.WARNING);
            return;
        }

        User user = new User("0", fn, ln, em, HashUtil.md5(pw));
        AuthService.register(user);
        showAlert("Success", "Account created! Please log in.", Alert.AlertType.INFORMATION);
        goToLogin(event);
    }

    @FXML
    private void goToLogin(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/finance2/loginPage.fxml"));
            Stage stage = (Stage) ((javafx.scene.Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void showAlert(String title, String msg, Alert.AlertType type) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setContentText(msg);
        a.showAndWait();
    }
}
