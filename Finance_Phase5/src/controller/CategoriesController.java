package controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.collections.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.event.ActionEvent;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import model.Category;
import service.CategoryService;
import java.util.List;

public class CategoriesController {

    @FXML private TextField            categoryName;
    @FXML private TextField            searchField;
    @FXML private ComboBox<String>     sortCombo;
    @FXML private TableView<Category>  table;
    @FXML private TableColumn<Category, String> colId;
    @FXML private TableColumn<Category, String> colName;

    private ObservableList<Category> list;
    private Category selectedCategory = null;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        sortCombo.setItems(FXCollections.observableArrayList("Sort by Name"));
        sortCombo.setOnAction(e -> handleSort());
        loadData();
    }

    private void loadData() {
        list = FXCollections.observableArrayList(CategoryService.getAll());
        table.setItems(list);
    }

    @FXML private void handleSearch() {
        String keyword = searchField.getText().trim();
        if (keyword.isEmpty()) { showAlert("Warning", "Enter a category name to search.", Alert.AlertType.WARNING); return; }
        List<Category> results = CategoryService.searchByName(keyword);
        if (results.isEmpty()) { showAlert("No Results", "No categories found for: \"" + keyword + "\"", Alert.AlertType.INFORMATION); return; }
        table.setItems(FXCollections.observableArrayList(results));
    }

    @FXML private void handleSort() {
        if (sortCombo.getValue() == null) return;
        table.setItems(FXCollections.observableArrayList(CategoryService.sortByName()));
    }

    @FXML private void handleSelect(MouseEvent event) {
        Category sel = table.getSelectionModel().getSelectedItem();
        if (sel != null) { selectedCategory = sel; categoryName.setText(sel.getName()); }
    }

    @FXML private void handleAdd() {
        String name = categoryName.getText().trim();
        if (name.isEmpty()) { showAlert("Warning", "Category name is required.", Alert.AlertType.WARNING); return; }
        if (CategoryService.isDuplicate(name)) { showAlert("Error", "Category already exists.", Alert.AlertType.ERROR); return; }
        CategoryService.addCategory(new Category("0", name));
        showAlert("Success", "Category added successfully.", Alert.AlertType.INFORMATION);
        clearForm(); loadData();
    }

    @FXML private void handleEdit() {
        if (selectedCategory == null) { showAlert("Warning", "Select a category first.", Alert.AlertType.WARNING); return; }
        String newName = categoryName.getText().trim();
        if (newName.isEmpty()) { showAlert("Warning", "Category name is required.", Alert.AlertType.WARNING); return; }
        if (!newName.equals(selectedCategory.getName()) && CategoryService.isDuplicate(newName)) {
            showAlert("Error", "Category name already exists.", Alert.AlertType.ERROR); return;
        }
        CategoryService.updateCategory(selectedCategory.getId(), newName);
        showAlert("Success", "Category updated.", Alert.AlertType.INFORMATION);
        clearForm(); loadData();
    }

    @FXML private void handleDelete() {
        if (selectedCategory == null) { showAlert("Warning", "Select a category first.", Alert.AlertType.WARNING); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setContentText("Delete \"" + selectedCategory.getName() + "\"?");
        if (confirm.showAndWait().get() != ButtonType.OK) return;
        CategoryService.deleteCategory(selectedCategory.getId());
        showAlert("Deleted", "Category deleted.", Alert.AlertType.INFORMATION);
        clearForm(); loadData();
    }

    private void clearForm() {
        categoryName.clear(); searchField.clear();
        sortCombo.setValue(null); selectedCategory = null;
        table.getSelectionModel().clearSelection();
    }

    @FXML private void goBack(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/finance2/Dashboard.fxml"));
            Stage stage = (Stage) ((Button) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void showAlert(String title, String msg, Alert.AlertType type) {
        Alert a = new Alert(type); a.setTitle(title); a.setContentText(msg); a.showAndWait();
    }
}
