package controller;

import javafx.application.Platform;
import javafx.collections.*;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import logic.AuthService;
import model.Category;
import model.Transaction;
import service.CategoryService;
import service.ReportService;
import service.TransactionService;

import java.time.LocalDate;
import java.util.List;

public class TransactionsController {

    @FXML private TableView<Transaction>                   table;
    @FXML private TableColumn<Transaction, String>         colId;
    @FXML private TableColumn<Transaction, Double>         colAmount;
    @FXML private TableColumn<Transaction, String>         colCategory;
    @FXML private TableColumn<Transaction, String>         colType;
    @FXML private TableColumn<Transaction, LocalDate>      colDate;
    @FXML private TableColumn<Transaction, String>         colDescription;

    @FXML private TextField              amount;
    @FXML private ComboBox<Category>     categoryBox;
    @FXML private ComboBox<String>       typeBox;
    @FXML private DatePicker             datePicker;
    @FXML private TextField              descriptionField;

    @FXML private TextField              searchCategoryField;
    @FXML private DatePicker             searchDatePicker;
    @FXML private ComboBox<String>       sortCombo;

    @FXML private ProgressIndicator      progressIndicator;
    @FXML private Label                  statusLabel;
    @FXML private Button                 refreshBtn;
    @FXML private Button                 summaryBtn;
    @FXML private Button                 cancelBtn;

    @FXML private Label incomeLabel;
    @FXML private Label expensesLabel;
    @FXML private Label balanceLabel;

    @FXML private TextArea summaryArea;

    private Transaction selectedTransaction = null;
    private Task<?>     currentTask         = null;

     

    @FXML
    public void initialize() {
        
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));
        colCategory.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getCategory() != null
                    ? data.getValue().getCategory().getName() : ""));

        
        typeBox.setItems(FXCollections.observableArrayList("Income", "Expense"));
        sortCombo.setItems(FXCollections.observableArrayList("Sort by Amount", "Sort by Date"));
        sortCombo.setOnAction(e -> handleSort());

        List<Category> cats = CategoryService.getAll();
        categoryBox.setItems(FXCollections.observableArrayList(cats));

        if (progressIndicator != null) progressIndicator.setVisible(false);
        if (cancelBtn != null) cancelBtn.setDisable(true);

        table.getSelectionModel().selectedItemProperty()
             .addListener((obs, old, sel) -> populateForm(sel));

        loadTransactions();
    }


    @FXML
    public void handleRefresh(ActionEvent event) { loadTransactions(); }

    private void loadTransactions() {
        String userId = AuthService.loggedInUserId;
        setTaskRunning(true);

        Task<List<Transaction>> task = new Task<List<Transaction>>() {
            @Override
            protected List<Transaction> call() {
                updateMessage("Loading transactions...");
                List<Transaction> all = TransactionService.getAll(userId);
                int n = all.size();
                for (int i = 0; i < n; i++) {
                    if (isCancelled()) break;
                    updateProgress(i + 1, n);
                    updateMessage("Loaded " + (i + 1) + "/" + n + " transactions");
                }
                return all;
            }
        };
        currentTask = task;
        bindStatus(task);

        task.setOnSucceeded(e -> {
            table.setItems(FXCollections.observableArrayList(task.getValue()));
            updateBalanceLabels(task.getValue());
            setTaskRunning(false);
            statusLabel.setText("Loaded " + task.getValue().size() + " transactions.");
        });
        task.setOnFailed(e -> {
            setTaskRunning(false);
            showAlert("Load Error", "Failed to load: " + task.getException().getMessage(), Alert.AlertType.ERROR);
        });
        task.setOnCancelled(e -> {
            setTaskRunning(false);
            statusLabel.setText("Refresh cancelled.");
        });

        new Thread(task, "transactions-load-task").start();
    }


    @FXML
    private void handleAdd(ActionEvent event) {
        String userId     = AuthService.loggedInUserId;
        Category category = categoryBox.getValue();
        String type       = typeBox.getValue();
        LocalDate date    = datePicker.getValue();
        double amt;
        try {
            amt = Double.parseDouble(amount.getText().trim());
        } catch (NumberFormatException e) {
            showAlert("Validation", "Amount must be a valid number.", Alert.AlertType.WARNING);
            return;
        }

        List<String> errors = TransactionService.validate(
            userId,
            category != null ? category.getId() : null,
            amt, type, date);
        if (!errors.isEmpty()) {
            showAlert("Validation Error", String.join("\n", errors), Alert.AlertType.WARNING);
            return;
        }

        String desc = descriptionField != null ? descriptionField.getText().trim() : "";
        Transaction t = new Transaction("0", null, category, amt, type, date, desc);
        t.setUser(new model.User(userId, "", "", "", ""));  // stub for FK
        try {
            TransactionService.add(t);
            showAlert("Success", "Transaction added.", Alert.AlertType.INFORMATION);
            clearForm();
            loadTransactions();
        } catch (Exception e) {
            showAlert("Error", "Failed to add: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }


    @FXML
    private void handleEdit(ActionEvent event) {
        if (selectedTransaction == null) {
            showAlert("Warning", "Select a transaction to edit.", Alert.AlertType.WARNING);
            return;
        }
        String userId     = AuthService.loggedInUserId;
        Category category = categoryBox.getValue();
        String type       = typeBox.getValue();
        LocalDate date    = datePicker.getValue();
        double amt;
        try {
            amt = Double.parseDouble(amount.getText().trim());
        } catch (NumberFormatException e) {
            showAlert("Validation", "Amount must be a valid number.", Alert.AlertType.WARNING);
            return;
        }

        List<String> errors = TransactionService.validate(
            userId, category != null ? category.getId() : null, amt, type, date);
        if (!errors.isEmpty()) {
            showAlert("Validation Error", String.join("\n", errors), Alert.AlertType.WARNING);
            return;
        }

        selectedTransaction.setCategory(category);
        selectedTransaction.setType(type);
        selectedTransaction.setAmount(amt);
        selectedTransaction.setDate(date);
        if (descriptionField != null)
            selectedTransaction.setDescription(descriptionField.getText().trim());

        try {
            TransactionService.update(selectedTransaction);
            showAlert("Success", "Transaction updated.", Alert.AlertType.INFORMATION);
            clearForm();
            loadTransactions();
        } catch (Exception e) {
            showAlert("Error", "Failed to update: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }


    @FXML
    private void handleDelete(ActionEvent event) {
        if (selectedTransaction == null) {
            showAlert("Warning", "Select a transaction to delete.", Alert.AlertType.WARNING);
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "Delete this transaction?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Delete");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    TransactionService.delete(selectedTransaction.getId());
                    clearForm();
                    loadTransactions();
                } catch (Exception e) {
                    showAlert("Error", "Failed to delete: " + e.getMessage(), Alert.AlertType.ERROR);
                }
            }
        });
    }


    @FXML
    private void handleGenerateSummary(ActionEvent event) {
        String userId = AuthService.loggedInUserId;
        setTaskRunning(true);
        if (summaryArea != null) summaryArea.clear();

        Task<String> task = new Task<String>() {
            @Override
            protected String call() {
                updateMessage("Generating category summary...");
                List<Transaction> all = TransactionService.getAll(userId);
                int n = all.size();
                for (int i = 0; i < n; i++) {
                    if (isCancelled()) return "Cancelled.";
                    updateProgress(i + 1, n);
                    updateMessage("Processed " + (i + 1) + "/" + n);
                }
                return ReportService.buildCategorySummaryText(all);
            }
        };
        currentTask = task;
        bindStatus(task);

        task.setOnSucceeded(e -> {
            if (summaryArea != null) summaryArea.setText(task.getValue());
            setTaskRunning(false);
            statusLabel.setText("Summary ready.");
        });
        task.setOnFailed(e -> {
            setTaskRunning(false);
            showAlert("Summary Error", task.getException().getMessage(), Alert.AlertType.ERROR);
        });
        task.setOnCancelled(e -> {
            setTaskRunning(false);
            if (summaryArea != null) summaryArea.setText("Summary generation cancelled.");
        });

        new Thread(task, "category-summary-task").start();
    }


    @FXML
    private void handleCancel(ActionEvent event) {
        if (currentTask != null && currentTask.isRunning()) {
            currentTask.cancel();
            showAlert("Cancelled", "Operation cancelled.", Alert.AlertType.INFORMATION);
        }
    }


    @FXML
    private void handleSearch(ActionEvent event) {
        String userId  = AuthService.loggedInUserId;
        String keyword = searchCategoryField != null ? searchCategoryField.getText().trim() : "";
        LocalDate date = searchDatePicker != null ? searchDatePicker.getValue() : null;

        List<Transaction> results;
        if (!keyword.isEmpty() && date != null)
            results = TransactionService.searchByCategoryAndDate(userId, keyword, date);
        else if (!keyword.isEmpty())
            results = TransactionService.searchByCategory(userId, keyword);
        else if (date != null)
            results = TransactionService.searchByDate(userId, date);
        else {
            loadTransactions(); return;
        }

        table.setItems(FXCollections.observableArrayList(results));
        updateBalanceLabels(results);
        statusLabel.setText("Found " + results.size() + " results.");
    }

    private void handleSort() {
        String userId = AuthService.loggedInUserId;
        String sel    = sortCombo.getValue();
        if (sel == null) return;
        List<Transaction> sorted = sel.contains("Amount")
            ? TransactionService.sortByAmount(userId)
            : TransactionService.sortByDate(userId);
        table.setItems(FXCollections.observableArrayList(sorted));
        updateBalanceLabels(sorted);
    }

    @FXML
    private void handleSelect(MouseEvent event) {
        Transaction sel = table.getSelectionModel().getSelectedItem();
        if (sel != null) populateForm(sel);
    }


    private void populateForm(Transaction t) {
        selectedTransaction = t;
        if (t == null) return;
        amount.setText(String.valueOf(t.getAmount()));
        typeBox.setValue(t.getType());
        categoryBox.setValue(t.getCategory());
        datePicker.setValue(t.getDate());
        if (descriptionField != null)
            descriptionField.setText(t.getDescription() != null ? t.getDescription() : "");
    }

    private void clearForm() {
        selectedTransaction = null;
        amount.clear();
        typeBox.setValue(null);
        categoryBox.setValue(null);
        datePicker.setValue(null);
        if (descriptionField != null) descriptionField.clear();
        if (searchCategoryField != null) searchCategoryField.clear();
        if (searchDatePicker != null) searchDatePicker.setValue(null);
        table.getSelectionModel().clearSelection();
    }

    private void updateBalanceLabels(List<Transaction> transactions) {
        double inc = transactions.stream().filter(t -> "Income".equalsIgnoreCase(t.getType()))
                .mapToDouble(Transaction::getAmount).sum();
        double exp = transactions.stream().filter(t -> "Expense".equalsIgnoreCase(t.getType()))
                .mapToDouble(Transaction::getAmount).sum();
        Platform.runLater(() -> {
            if (incomeLabel   != null) incomeLabel.setText(String.format("$%.2f", inc));
            if (expensesLabel != null) expensesLabel.setText(String.format("$%.2f", exp));
            if (balanceLabel  != null) balanceLabel.setText(String.format("$%.2f", inc - exp));
        });
    }

    private void setTaskRunning(boolean running) {
        if (progressIndicator != null) progressIndicator.setVisible(running);
        if (refreshBtn  != null) refreshBtn.setDisable(running);
        if (summaryBtn  != null) summaryBtn.setDisable(running);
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
