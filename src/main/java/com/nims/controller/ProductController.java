package com.nims.controller;

import com.nims.model.Product;
import com.nims.service.ProductService;
import com.nims.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.util.List;

public class ProductController {

    // Table
    @FXML private TextField          searchField;
    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product,String>  colName;
    @FXML private TableColumn<Product,String>  colSku;
    @FXML private TableColumn<Product,String>  colBarcode;
    @FXML private TableColumn<Product,String>  colCategory;
    @FXML private TableColumn<Product,String>  colUnit;
    @FXML private TableColumn<Product,Integer> colThreshold;
    @FXML private TableColumn<Product,Integer> colQty;

    // Add form panel
    @FXML private VBox    formPanel;
    @FXML private TextField txtName, txtSku, txtBarcode, txtCategory, txtUnit;
    @FXML private Spinner<Integer> spnThreshold, spnReorderQty;
    @FXML private Label   formError;

    private final ProductService productService = new ProductService();

    @FXML
    public void initialize() {
        // Block STAFF from this screen
        if (!SessionManager.isManager()) {
            showError("Access denied. Managers only.");
            return;
        }

        colName.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getName()));
        colSku.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getSku()));
        colBarcode.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getBarcode()));
        colCategory.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getCategory()));
        colUnit.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getUnit()));
        colThreshold.setCellValueFactory(d -> new javafx.beans.property.SimpleObjectProperty<>(d.getValue().getMinThreshold()));
        colQty.setCellValueFactory(d -> new javafx.beans.property.SimpleObjectProperty<>(d.getValue().getCurrentQuantity()));

        spnThreshold.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 9999, 10));
        spnReorderQty.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 9999, 50));

        formPanel.setVisible(false);
        formPanel.setManaged(false);

        loadProducts();

        searchField.textProperty().addListener((obs, o, newVal) -> {
            if (newVal.isBlank()) loadProducts();
            else productTable.setItems(FXCollections.observableArrayList(productService.search(newVal)));
        });
    }

    private void loadProducts() {
        productTable.setItems(FXCollections.observableArrayList(productService.getAllWithStock()));
    }

    @FXML private void handleShowAddForm() {
        formPanel.setVisible(true);
        formPanel.setManaged(true);
        clearForm();
    }

    @FXML private void handleSave() {
        formError.setText("");
        try {
            productService.addProduct(
                txtName.getText(), txtSku.getText(), txtBarcode.getText(), txtCategory.getText(),
                txtUnit.getText(), spnThreshold.getValue(), spnReorderQty.getValue()
            );
            loadProducts();
            formPanel.setVisible(false);
            formPanel.setManaged(false);
            clearForm();
        } catch (Exception e) {
            formError.setText(e.getMessage());
        }
    }

    @FXML private void handleCancelForm() {
        formPanel.setVisible(false);
        formPanel.setManaged(false);
        clearForm();
    }

    private void clearForm() {
        txtName.clear(); txtSku.clear(); txtBarcode.clear(); txtCategory.clear(); txtUnit.clear();
        formError.setText("");
    }

    @FXML private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/nims/views/dashboard.fxml"));
            Stage stage = (Stage) searchField.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 900, 600));
            stage.setTitle("NIMS - Dashboard");
        } catch (Exception e) { showError(e.getMessage()); }
    }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        alert.showAndWait();
    }
}