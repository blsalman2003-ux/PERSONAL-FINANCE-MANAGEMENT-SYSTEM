package controller;

import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import logic.AuthService;
import model.Transaction;
import service.ReportService;
import service.TransactionService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public class FinancialStatementController {

    @FXML private DatePicker        fromDatePicker;
    @FXML private DatePicker        toDatePicker;
    @FXML private ComboBox<String>  categoryFilter;   
    @FXML private Button            generateBtn;
    @FXML private Button            cancelBtn;
    @FXML private ProgressIndicator progressIndicator;
    @FXML private Label             statusLabel;
    @FXML private TextArea          statementArea;

    private Task<String> currentTask = null;

    @FXML
    public void initialize() {
        progressIndicator.setVisible(false);
        cancelBtn.setDisable(true);

        fromDatePicker.setValue(YearMonth.now().atDay(1));
        toDatePicker.setValue(YearMonth.now().atEndOfMonth());

        if (categoryFilter != null) {
            categoryFilter.getItems().add("All Categories");
            service.CategoryService.getAll()
                .forEach(c -> categoryFilter.getItems().add(c.getName()));
            categoryFilter.setValue("All Categories");
        }
    }


    @FXML
    private void handleGenerate(ActionEvent event) {
        String userId = AuthService.loggedInUserId;
        if (userId == null) {
            showAlert("Error", "No user logged in.", Alert.AlertType.ERROR);
            return;
        }

        LocalDate from = fromDatePicker.getValue();
        LocalDate to   = toDatePicker.getValue();

        if (from == null || to == null) {
            showAlert("Validation", "Please select both start and end dates.", Alert.AlertType.WARNING);
            return;
        }
        if (from.isAfter(to)) {
            showAlert("Validation", "Start date must not be after end date.", Alert.AlertType.WARNING);
            return;
        }

        setRunning(true);
        statementArea.clear();

        currentTask = new Task<String>() {
            @Override
            protected String call() throws Exception {
                updateMessage("Fetching transactions...");

                List<Transaction> transactions =
                    TransactionService.getByDateRange(userId, from, to);

                if (transactions.isEmpty()) {
                    return "No transactions found for the selected range.";
                }

                int n = transactions.size();
                for (int i = 0; i < n; i++) {
                    if (isCancelled()) return "Cancelled.";
                    updateProgress(i + 1, n);
                    updateMessage("Processed " + (i + 1) + "/" + n + " transactions");
                }

                String catFilter = categoryFilter != null ? categoryFilter.getValue() : null;
                if (catFilter != null && !"All Categories".equals(catFilter)) {
                    final String cf = catFilter;
                    transactions = transactions.stream()
                        .filter(t -> t.getCategory() != null &&
                                     t.getCategory().getName().equals(cf))
                        .collect(java.util.stream.Collectors.toList());
                }

                return ReportService.buildFinancialStatement(transactions, from, to);
            }
        };

        progressIndicator.visibleProperty().bind(currentTask.runningProperty());
        generateBtn.disableProperty().bind(currentTask.runningProperty());
        cancelBtn.disableProperty().bind(currentTask.runningProperty().not());
        statusLabel.textProperty().bind(currentTask.messageProperty());

        currentTask.setOnSucceeded(e -> {
            unbindUI();
            statementArea.setText(currentTask.getValue());
            statusLabel.setText("Statement generated.");
            setRunning(false);
        });

        currentTask.setOnFailed(e -> {
            unbindUI();
            setRunning(false);
            showAlert("Error",
                "Failed to generate statement:\n" + currentTask.getException().getMessage(),
                Alert.AlertType.ERROR);
        });

        currentTask.setOnCancelled(e -> {
            unbindUI();
            setRunning(false);
            statementArea.setText("Statement generation cancelled.");
            showAlert("Cancelled", "Statement generation canceled.", Alert.AlertType.INFORMATION);
        });

        new Thread(currentTask, "financial-statement-task").start();
    }

    @FXML
    private void handleCancel(ActionEvent event) {
        if (currentTask != null && currentTask.isRunning()) {
            currentTask.cancel();
        }
    }


    private void setRunning(boolean running) {
        if (!running) {
            progressIndicator.setVisible(false);
            generateBtn.setDisable(false);
            cancelBtn.setDisable(true);
        }
    }

    private void unbindUI() {
        progressIndicator.visibleProperty().unbind();
        generateBtn.disableProperty().unbind();
        cancelBtn.disableProperty().unbind();
        statusLabel.textProperty().unbind();
    }

    @FXML
    private void goBack(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/finance2/Dashboard.fxml"));
            Stage stage = (Stage) ((javafx.scene.Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void showAlert(String title, String msg, Alert.AlertType type) {
        Alert a = new Alert(type); a.setTitle(title); a.setContentText(msg); a.showAndWait();
    }
}
