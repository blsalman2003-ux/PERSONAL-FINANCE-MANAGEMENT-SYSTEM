package controller;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.event.ActionEvent;
import javafx.stage.Stage;
import logic.AuthService;
import service.ReportService;

public class DashboardController {

    @FXML private Label welcomeLabel;
    @FXML private Label incomeLabel;
    @FXML private Label expensesLabel;
    @FXML private Label balanceLabel;
    @FXML private ProgressIndicator progressIndicator;

    @FXML
    public void initialize() {
        String name = AuthService.loggedInUserName != null ? AuthService.loggedInUserName : "User";
        welcomeLabel.setText("Welcome, " + name + "!");
        loadBalance();
    }

    private void loadBalance() {
        String userId = AuthService.loggedInUserId;
        if (userId == null) return;

        if (progressIndicator != null) progressIndicator.setVisible(true);

        Task<double[]> task = new Task<double[]>() {
            @Override
            protected double[] call() {
                double income  = ReportService.getTotalIncome(userId);
                double expense = ReportService.getTotalExpense(userId);
                double balance = income - expense;
                return new double[]{income, expense, balance};
            }
        };

        task.setOnSucceeded(e -> {
            double[] r = task.getValue();
            if (incomeLabel   != null) incomeLabel.setText(String.format("$%.2f", r[0]));
            if (expensesLabel != null) expensesLabel.setText(String.format("$%.2f", r[1]));
            if (balanceLabel  != null) balanceLabel.setText(String.format("$%.2f", r[2]));
            if (progressIndicator != null) progressIndicator.setVisible(false);
        });
        task.setOnFailed(e -> {
            if (progressIndicator != null) progressIndicator.setVisible(false);
        });

        new Thread(task, "dashboard-balance-task").start();
    }

    @FXML private void goToTransactions(ActionEvent event) { loadScene("/finance2/Transactions.fxml", event); }
    @FXML private void goToCategories(ActionEvent event)   { loadScene("/finance2/Categories.fxml",  event); }
    @FXML private void goToReports(ActionEvent event)      { loadScene("/finance2/Reports.fxml",     event); }
    @FXML private void goToStatement(ActionEvent event)    { loadScene("/finance2/FinancialStatement.fxml", event); }
    @FXML private void handleRefresh(ActionEvent event)    { loadBalance(); }

    @FXML
    private void logout(ActionEvent event) {
        AuthService.logout();
        loadScene("/finance2/loginPage.fxml", event);
    }

    private void loadScene(String fxml, ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxml));
            Stage stage = (Stage) ((javafx.scene.Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (Exception e) { e.printStackTrace(); }
    }
}
