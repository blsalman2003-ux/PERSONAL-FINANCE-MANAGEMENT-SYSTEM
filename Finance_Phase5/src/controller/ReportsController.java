package controller;

import javafx.collections.*;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import logic.AuthService;
import model.CategorySummaryEntry;
import model.Transaction;
import service.ReportService;
import service.TransactionService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public class ReportsController {

    @FXML private Label incomeLabel;
    @FXML private Label expenseLabel;
    @FXML private Label balanceLabel;
    @FXML private TableView<CategorySummaryEntry>              summaryTable;
    @FXML private TableColumn<CategorySummaryEntry, String>    colCategory;
    @FXML private TableColumn<CategorySummaryEntry, Double>    colTotal;

    @FXML private ComboBox<String>  reportTypeCombo;
    @FXML private DatePicker        fromDatePicker;
    @FXML private DatePicker        toDatePicker;
    @FXML private TextArea          reportArea;
    @FXML private ProgressIndicator progressIndicator;
    @FXML private Label             statusLabel;
    @FXML private Button            generateBtn;
    @FXML private Button            cancelBtn;

    private Task<?> currentTask = null;

    @FXML
    public void initialize() {
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));

        if (reportTypeCombo != null)
            reportTypeCombo.setItems(FXCollections.observableArrayList(
                "Monthly Report",
                "Category Summary",
                "Income Report",
                "Expense Report",
                "Balance Summary"));

        if (progressIndicator != null) progressIndicator.setVisible(false);
        if (cancelBtn != null) cancelBtn.setDisable(true);

        if (fromDatePicker != null) fromDatePicker.setValue(YearMonth.now().atDay(1));
        if (toDatePicker   != null) toDatePicker.setValue(YearMonth.now().atEndOfMonth());

        loadReport();
    }


    @FXML
    public void loadReport() {
        String userId = AuthService.loggedInUserId != null ? AuthService.loggedInUserId : "1";
        setTaskRunning(true);

        Task<double[]> task = new Task<double[]>() {
            @Override
            protected double[] call() {
                updateMessage("Loading report data...");
                double income  = ReportService.getTotalIncome(userId);
                double expense = ReportService.getTotalExpense(userId);
                return new double[]{income, expense, income - expense};
            }
        };

        task.setOnSucceeded(e -> {
            double[] r = task.getValue();
            incomeLabel.setText(String.format("$%.2f", r[0]));
            expenseLabel.setText(String.format("$%.2f", r[1]));
            balanceLabel.setText(String.format("$%.2f", r[2]));
            summaryTable.setItems(FXCollections.observableArrayList(
                ReportService.getCategorySummaryList(userId)));
            setTaskRunning(false);
            if (statusLabel != null) statusLabel.setText("Report loaded.");
        });
        task.setOnFailed(e -> {
            setTaskRunning(false);
            showAlert("Error", "Failed to load report.", Alert.AlertType.ERROR);
        });

        new Thread(task, "report-load-task").start();
    }


    @FXML
    private void handleGenerateReport(ActionEvent event) {
        String userId = AuthService.loggedInUserId;
        if (userId == null) { showAlert("Error", "No user logged in.", Alert.AlertType.ERROR); return; }

        String reportType = reportTypeCombo != null ? reportTypeCombo.getValue() : null;
        if (reportType == null) {
            showAlert("Validation", "Please select a report type.", Alert.AlertType.WARNING);
            return;
        }

        LocalDate from = fromDatePicker != null ? fromDatePicker.getValue() : null;
        LocalDate to   = toDatePicker   != null ? toDatePicker.getValue()   : null;

        if (from == null || to == null) {
            showAlert("Validation", "Please select a date range.", Alert.AlertType.WARNING);
            return;
        }
        if (from.isAfter(to)) {
            showAlert("Validation", "Start date must be before end date.", Alert.AlertType.WARNING);
            return;
        }

        setTaskRunning(true);
        if (reportArea != null) reportArea.clear();

        Task<String> task = new Task<String>() {
            @Override
            protected String call() throws Exception {
                updateMessage("Generating " + reportType + "...");
                List<Transaction> transactions = TransactionService.getByDateRange(userId, from, to);

                int n = transactions.size();
                if (n == 0) return "No data found for the selected report.";

                for (int i = 0; i < n; i++) {
                    if (isCancelled()) return "Cancelled.";
                    updateProgress(i + 1, n);
                    updateMessage("Processed " + (i + 1) + "/" + n + " transactions");
                }

                if ("Category Summary".equals(reportType)) {
                    return ReportService.buildCategorySummaryText(transactions);
                } else if ("Monthly Report".equals(reportType)) {
                    return ReportService.buildMonthlyReport(transactions,
                            from.getMonth() + " " + from.getYear());
                } else if ("Income Report".equals(reportType)) {
                    return buildFilteredReport(transactions, "Income");
                } else if ("Expense Report".equals(reportType)) {
                    return buildFilteredReport(transactions, "Expense");
                } else {
                    return ReportService.buildFinancialStatement(transactions, from, to);
                }
            }
        };
        currentTask = task;
        bindStatus(task);

        task.setOnSucceeded(e -> {
            if (reportArea != null) reportArea.setText(task.getValue());
            setTaskRunning(false);
            statusLabel.setText("Report ready.");
        });
        task.setOnFailed(e -> {
            setTaskRunning(false);
            showAlert("Report Error", "Failed: " + task.getException().getMessage(), Alert.AlertType.ERROR);
        });
        task.setOnCancelled(e -> {
            setTaskRunning(false);
            if (reportArea != null) reportArea.setText("Report generation cancelled.");
            showAlert("Cancelled", "Report generation cancelled.", Alert.AlertType.INFORMATION);
        });

        new Thread(task, "report-generate-task").start();
    }

    @FXML
    private void handleCancel(ActionEvent event) {
        if (currentTask != null && currentTask.isRunning()) currentTask.cancel();
    }


    private String buildFilteredReport(List<Transaction> transactions, String type) {
        StringBuilder sb = new StringBuilder();
        sb.append("===== ").append(type.toUpperCase()).append(" REPORT =====\n\n");
        double total = 0;
        for (Transaction t : transactions) {
            if (!type.equalsIgnoreCase(t.getType())) continue;
            String cat = t.getCategory() != null ? t.getCategory().getName() : "Unknown";
            sb.append(String.format("  %-12s  %-20s  $%.2f%n",
                t.getDate(), cat, t.getAmount()));
            total += t.getAmount();
        }
        sb.append(String.format("%n%-34s  $%.2f%n", "Total " + type + ":", total));
        return sb.toString();
    }

    private void setTaskRunning(boolean running) {
        if (progressIndicator != null) progressIndicator.setVisible(running);
        if (generateBtn != null) generateBtn.setDisable(running);
        if (cancelBtn   != null) cancelBtn.setDisable(!running);
    }

    private void bindStatus(Task<?> task) {
        if (statusLabel != null) {
            statusLabel.textProperty().unbind();
            statusLabel.textProperty().bind(task.messageProperty());
            task.setOnSucceeded(e -> statusLabel.textProperty().unbind());
            task.setOnFailed(e    -> statusLabel.textProperty().unbind());
            task.setOnCancelled(e -> statusLabel.textProperty().unbind());
        }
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
